package com.dao.matrixMap;

import com.dao.collision3.Geometric.GeometricSys3;
import com.dao.certificate.dto.LimitValidationDTO;
import com.dao.certificate.service.SystemInfoService;
import com.dao.collision3.model.Box3;
import com.dao.common.ResultCode;
import com.dao.common.Status;
import com.dao.common.exception.RMSException;
import com.dao.common.log.RMSLogService;
import com.dao.dto.base.ResultDTO;
import com.dao.entity.action.ParamType;
import com.dao.entity.model.VehicleModel;
import com.dao.entity.resource.ResourceGroup;
import com.dao.entity.vehicle.VehicleInfo;
import com.dao.interceptor.UserThreadLocalManager;
import com.dao.common.annotation.LazyInjectOnce;
import com.dao.matrixMap.dto.CachedSiteMapDTO;
import com.dao.matrixMap.entity.*;
import com.dao.matrixMap.entity.charger.MapCharger;
import com.dao.matrixMap.entity.logic.*;
import com.dao.memory.CommonSiteMemory;
import com.dao.memory.CommonSiteMemoryManager;
import com.dao.memory.GlobalMemory;
import com.dao.memory.MapMemory;
import com.dao.message.MessagePub;
import com.dao.resource.service.ResourceGroupService;
import com.dao.station.*;
import com.dao.storage.StorageRepository;
import com.dao.traffic.area.entity.LArea;
import com.dao.traffic.estop.EStopService;
import com.dao.traffic.estop.entity.EStop;
import com.dao.traffic.estop.entity.EStopType;
import com.dao.traffic.larea.LAreaService;
import com.dao.translate.I18nService;
import com.dao.util.*;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;
import java.io.IOException;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
public class MatrixMapService {

    private RMSLogService rmsLogService;

    @Autowired
    void initLog(RMSLogService rmsLogService) {
        rmsLogService.setLog(log);
        this.rmsLogService = rmsLogService;
    }

    @Autowired
    private MatrixMapRepository matrixMapRepository;

    @Autowired
    private LayoutRepository layoutRepository;
    @Autowired
    private ScopeRepository scopeRepository;
    @Autowired
    private MongoTemplate mongoTemplate;
    @Autowired
    private CommonSiteMemoryManager commonSiteMemoryManager;
    @Autowired
    private MatrixMapHistoryRepository matrixMapHistoryRepository;
    @Autowired
    private LayoutHistoryRepository layoutHistoryRepository;
    @Autowired
    private EStopService eStopService;
    @Autowired
    private LAreaService lAreaService;

    @LazyInjectOnce
    private ResourceGroupService resourceGroupService;

    @LazyInjectOnce
    private SystemInfoService systemInfoService;

    @Autowired
    private StationDetailRepository stationDetailRepository;

    @Autowired
    private StorageRepository storageRepository;

    @LazyInjectOnce
    private MessagePub messagePub;

    @Autowired
    private StationService stationService;

    @Autowired
    private MatrixModelRepository matrixModelRepository;

    @LazyInjectOnce
    private I18nService i18nService;

    /**
     * 根据子地图id获取路线
     * @param mapId
     * @return
     */
    public Map<String,ScopeInfo> getMatrixMapScope(String mapId) {
        List<ScopeInfo> scopeInfos = scopeRepository.findByMapId(mapId);
        Map<String,ScopeInfo> scopeInfoMap = new HashMap<>();
        if(!CollectionUtils.isEmpty(scopeInfos)){
            for(ScopeInfo scopeInfo : scopeInfos){
                scopeInfoMap.put(scopeInfo.getCode(),scopeInfo);
            }
        }
        return scopeInfoMap;
    }

    /**
     * 根据子地图id获取路线
     * @param layoutId
     * @return
     */
    public Map<String,Map<String,ScopeInfo>> getMatrixMapScopes(String layoutId,String areaCode) {
        if(layoutId != null && areaCode != null){
            Layout layout = layoutRepository.findById(layoutId).orElse(null);
            if(layout != null && layout.getAreaList() != null){
                LogicMap logicMap = layout.getAreaList().get(areaCode);
                if(logicMap != null && logicMap.getMapList() != null){
                    List<ScopeInfo> scopeInfos = scopeRepository.findByMapIdIn(new ArrayList<>(logicMap.getMapList().keySet()));
                    if(!CollectionUtils.isEmpty(scopeInfos)){
                        Map<String,Map<String,ScopeInfo>> scopeInfoMap = new HashMap<>();
                        for(ScopeInfo scopeInfo : scopeInfos){
                            Map<String,ScopeInfo> scopes = scopeInfoMap.get(scopeInfo.getMapId());
                            if(scopes == null){
                                scopes = new HashMap<>();
                            }
                            scopes.put(scopeInfo.getCode(),scopeInfo);
                            scopeInfoMap.put(scopeInfo.getMapId(),scopes);
                        }
                        return scopeInfoMap;
                    }
                }
            }
        }
        return null;
    }

    /**
     * 删除子地图路线
     * @param mapId
     * @param scopeCode
     */
    public void deleteScope(String mapId, String scopeCode) {
        MatrixMap matrixMap = matrixMapRepository.findById(mapId).orElse(null);
        if(matrixMap != null){
            matrixMap.getScopeMap().remove(scopeCode);
            String scopeId = ScopeInfo.createId(mapId,scopeCode);
            scopeRepository.deleteById(scopeId);
            if(matrixMap.getScopeMap() != null && matrixMap.getScopeMap().containsKey(scopeCode)){
                matrixMap.getScopeMap().remove(scopeCode);
                matrixMapRepository.save(matrixMap);
                if(checkMatrixMapIsActive(matrixMap)){
                    notifyMatrixMapRefreshed(matrixMap.getSiteId(),mapId,null,null);
                }
            }
        }
    }

    public void updateMatrixMapLayoutIdAndAreaCode(String mapId, String layoutId, String areaCode) {
        MatrixMap matrixMap = matrixMapRepository.findById(mapId).orElse(null);
        if(matrixMap != null){
            matrixMap.setLayoutId(layoutId);
            matrixMap.setAreaCode(areaCode);
            matrixMapRepository.save(matrixMap);
            if(checkMatrixMapIsActive(matrixMap)){
                notifyMatrixMapRefreshed(matrixMap.getSiteId(),mapId,null,MapMemory.cachedSiteMapDTOMap.get(matrixMap.getSiteId()).getMap());
            }
        }
    }

    public List<Layout> getSiteMapIdList(int siteId) {
        List<Layout> layouts = layoutRepository.findBySiteId(siteId);
        if(!CollectionUtils.isEmpty(layouts)){
            for(Layout layout : layouts){
                if(!CollectionUtils.isEmpty(layout.getAreaList())){
                    List<Elevator> elevators = layout.getElevatorList();
                    Map<String,String> elevatorLocations = new HashMap<>();
                    Map<String,Cell> naviCellMap = new HashMap<>();
                    Map<String,SysCell> sysCellMap = new HashMap<>();
                    if(!CollectionUtils.isEmpty(elevators)){
                        for(Elevator elevator : elevators){
                            List<String> interiorLocations = elevator.getInteriorCell();
                            if(!CollectionUtils.isEmpty(interiorLocations)){
                                for(String locationId : interiorLocations){
                                    elevatorLocations.putIfAbsent(locationId,elevator.getCode());
                                }
                            }
                        }
                    }
                    for(LogicMap logicMap : layout.getAreaList().values()){
                        if(logicMap.getMapList() != null){
                            Map<String,LogicMapArea> logicMapAreaMap = logicMap.getMapList();
                            List<MatrixMap> matrixMaps = matrixMapRepository.findByIdIn(new ArrayList<>(logicMapAreaMap.keySet()));
                            if(!CollectionUtils.isEmpty(matrixMaps)){
                                for(MatrixMap matrixMap : matrixMaps){
                                    if(matrixMap != null){
                                        LogicMapArea logicMapArea = logicMapAreaMap.get(matrixMap.getId());
                                        if(logicMapArea != null){
                                            logicMapArea.setName(matrixMap.getName());
                                            logicMapArea.setLocationIdPrefix(matrixMap.getLocationIdPrefix());
                                            logicMapArea.setRouteMap(matrixMap.getScopeMap());
                                        }
                                        if(matrixMap.getCellMap() != null){
                                            for(Map.Entry<String,Cell> cellEntry : matrixMap.getCellMap().entrySet()){
                                                Cell cell = cellEntry.getValue();
                                                if(cell != null && (cell.getDisabled() == null || !cell.getDisabled())){
                                                    //导航点
                                                    cell.setAreaCode(matrixMap.getAreaCode());
                                                    String naviIdKey = cell.getNaviId();
                                                    naviCellMap.put(naviIdKey+"-"+matrixMap.getId(),cell);

                                                    //location
                                                    String locationId = cell.getLocationId();
                                                    SysCell sysCell = new SysCell();
                                                    sysCell.setLocationId(locationId);
                                                    sysCell.setX(cell.getX());
                                                    sysCell.setY(cell.getY());

                                                    SysCell old = sysCellMap.putIfAbsent(locationId,sysCell);
                                                    if(old != null){
                                                        boolean flag = true;
                                                        if(!old.getAreaCode().equals(sysCell.getAreaCode())){
                                                            flag = false;
                                                        }
                                                        sysCell = old;
                                                        if(!flag){
                                                            sysCell.setAreaCode(ParamType.ELEVATOR.toString());
                                                        }
                                                    }else{
                                                        sysCell.setAreaCode(cell.getAreaCode());
                                                    }
                                                    if(elevatorLocations.containsKey(locationId)){
                                                        sysCell.setElevatorCode(elevatorLocations.get(locationId));
                                                    }
                                                    Map<String,Cell> cellMap = sysCell.getCellMap();
                                                    cellMap.put(matrixMap.getId(),cell);
                                                    sysCellMap.put(locationId,sysCell);
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        return layouts;
    }

    public Layout findSiteMapById(String mapId) {
        return layoutRepository.findById(mapId).orElse(null);
    }

    /**
     * 获取全部激活的地图的siteId
     *
     * @return
     */
    public Set<Integer> getActiveMapSiteId() {
        return this.getAllActiveMap().keySet();
    }

    public MatrixMap findMapById(String mapId) {
        MatrixMap matrixMap = matrixMapRepository.findById(mapId).orElse(null);
        if(matrixMap != null){
            if(!CollectionUtils.isEmpty(matrixMap.getScopeMap())){
                Map<String,ScopeInfo> scopeInfoMap = new HashMap<>();
                for(String scopeCode : matrixMap.getScopeMap().keySet()){
                    String scopeId = ScopeInfo.createId(matrixMap.getId(),scopeCode);
                    scopeRepository.findById(scopeId).ifPresent(scopeInfo -> scopeInfoMap.put(scopeInfo.getCode(), scopeInfo));
                }
                matrixMap.setRouteMap(scopeInfoMap);
            }
        }
        return matrixMap;
    }

    /**
     * 根据siteId 返回被激活的地图
     *
     * @param siteId
     */
    public Map<String,MatrixMap> getMatrixMapBySiteAndSiteMapArea(Integer siteId,String layoutId,String areaCode) {
        Query query = new Query();
        Criteria c1 = new Criteria();
        if (siteId != null) {
            c1.and("siteId").is(siteId);
        }

        if (!StringUtils.isEmpty(layoutId)) {
            c1.and("layoutId").is(layoutId);
        }

        if (!StringUtils.isEmpty(areaCode)){
            c1.and("areaCode").is(areaCode);
        }
        query.addCriteria(c1);
        List<MatrixMap> matrixMaps = mongoTemplate.find(query,MatrixMap.class);
        Map<String,MatrixMap> matrixMapMap = new HashMap<>();
        for(MatrixMap map : matrixMaps){
            if(!CollectionUtils.isEmpty(map.getScopeMap())){
                Map<String,ScopeInfo> scopeInfoMap = new HashMap<>();
                for(String scopeCode : map.getScopeMap().keySet()){
                    String scopeId = ScopeInfo.createId(map.getId(),scopeCode);
                    scopeRepository.findById(scopeId).ifPresent(scopeInfo -> scopeInfoMap.put(scopeInfo.getCode(), scopeInfo));
                }
                map.setRouteMap(scopeInfoMap);
            }
            matrixMapMap.put(map.getId(),map);
        }
        return matrixMapMap;
    }

    public Layout saveSiteMap(Layout layout) {
        if (null != layout && layout.getSiteId() != null && layout.getAreaList() != null) {
            //            Map<Integer, CachedMapDTO> mapDTOMap = getAllActiveMap();
            int count = MapMemory.cachedSiteMapDTOMap.size();
            if(MapMemory.cachedSiteMapDTOMap.containsKey(layout.getSiteId())){
                count = count - 1;
            }
            LimitValidationDTO limitValidationDTO = null;
            try {
                limitValidationDTO = systemInfoService.checkMap(layout,count);
            } catch (Exception e) {
                e.printStackTrace();
            }
            if(null != limitValidationDTO && !limitValidationDTO.isValid()){
                throw new RMSException(ResultCode.FAILED.getCode(), limitValidationDTO.getMessage());
            }

            Map<String, AbstractMapService> abstractMapServiceMap = SpringUtil.getApplicationContext().getBeansOfType(AbstractMapService.class);
            for(AbstractMapService abstractMapService : abstractMapServiceMap.values()){
                try {
                    ResultDTO<List<String>> result = abstractMapService.checkLayout(layout);
                    if(result != null && "-1".equals(result.getCode())){
                        List<String> data = result.getData();
                        if(data == null){
                            data = new ArrayList<>();
                        }
                        throw new RMSException(ResultCode.FAILED.getCode(),result.getMessage(),data.toArray());
                    }
                }catch (Throwable e){
                    rmsLogService.error(layout.getSiteId(),"地图校验[{}]异常{}!",abstractMapService.getClass().getName(),Util.getExceptionInfo(e));
                }

            }
            Layout mapReturn = layoutRepository.save(layout);
            String mapId = mapReturn.getId();
            if(mapReturn.getActiveFlag() != null && mapReturn.getActiveFlag()){
                notifyActiveMapRefreshed(mapReturn.getSiteId(), mapId);
            }
            addLayoutHistory(mapReturn);
            return mapReturn;
        }
        return null;
    }

    public Layout updateMatrixMap(SaveMapDTO saveMapDTO){
        if(saveMapDTO != null && saveMapDTO.getSiteMapId() != null && saveMapDTO.getAreaCode() != null){
            Layout layout = layoutRepository.findById(saveMapDTO.getSiteMapId()).orElse(null);
            if(layout != null){
                boolean isActive = false;
                if(MapMemory.cachedSiteMapDTOMap.get(layout.getSiteId()) != null){
                    Layout memoryLayout = MapMemory.cachedSiteMapDTOMap.get(layout.getSiteId()).getMap();
                    if(memoryLayout != null && layout.getId().equals(memoryLayout.getId())){
                        layout = memoryLayout;
                        isActive = true;
                    }
                }
                Map<String, LogicMap> logicAreaList = layout.getAreaList();
                if(logicAreaList != null){
                    LogicMap logicMap = logicAreaList.get(saveMapDTO.getAreaCode());
                    if(logicMap != null){
                        Map<String, LogicMapArea> mapList = logicMap.getMapList();
                        if(mapList == null){
                            mapList = new HashMap<>();
                        }
                        if(saveMapDTO.getDeleteMapId() != null){
                            mapList.remove(saveMapDTO.getDeleteMapId());
                            layoutRepository.save(layout);
                            MatrixMap matrixMap = matrixMapRepository.findById(saveMapDTO.getDeleteMapId()).orElse(null);
                            if(matrixMap != null){
                                matrixMap.setLayoutId(null);
                                matrixMap.setAreaCode(null);
                                matrixMapRepository.save(matrixMap);
                                if(isActive){
                                    notifyMatrixMapRefreshed(layout.getSiteId(), null, matrixMap.getId(), layout);
                                }
                            }
                        }
                        if(saveMapDTO.getMapId() != null){
                            MatrixMap matrixMap = matrixMapRepository.findById(saveMapDTO.getMapId()).orElse(null);
                            if(matrixMap != null){
                                LogicMapArea mapArea = new LogicMapArea();
                                mapArea.setId(matrixMap.getId());
                                mapArea.setName(matrixMap.getName());
                                mapArea.setAdditional(matrixMap.getAdditional());
                                mapArea.setLocationIdPrefix(matrixMap.getLocationIdPrefix());
                                mapArea.setReadOnly(matrixMap.getReadOnly());
                                mapList.put(matrixMap.getId(),mapArea);
                                logicMap.setMapList(mapList);
                                layoutRepository.save(layout);
                                matrixMap.setLayoutId(layout.getId());
                                matrixMap.setAreaCode(saveMapDTO.getAreaCode());
                                matrixMapRepository.save(matrixMap);
                                if(isActive){
                                    notifyMatrixMapRefreshed(layout.getSiteId(), matrixMap.getId(), null, layout);
                                }
                            }
                        }
                    }
                }
                addLayoutHistory(layout);
                return layout;
            }
        }
        return null;
    }

    public MatrixMap saveMap(MatrixMap map,Integer siteId) {
        if (null != map && siteId != null) {
            map.setSiteId(siteId);
            LimitValidationDTO limitValidationDTO = null;
            try {
                limitValidationDTO = systemInfoService.checkMap(map);
            } catch (Exception e) {
                e.printStackTrace();
            }
            if(null != limitValidationDTO && !limitValidationDTO.isValid()){
                throw new RMSException(ResultCode.FAILED.getCode(), limitValidationDTO.getMessage());
            }
            Map<String, AbstractMapService> abstractMapServiceMap = SpringUtil.getApplicationContext().getBeansOfType(AbstractMapService.class);
            for(AbstractMapService abstractMapService : abstractMapServiceMap.values()){
                try {
                    ResultDTO<List<String>>  result = abstractMapService.checkMap(map);
                    if(result != null && "-1".equals(result.getCode())){
                        List<String> data = result.getData();
                        if(data == null){
                            data = new ArrayList<>();
                        }
                        throw new RMSException(ResultCode.FAILED.getCode(),result.getMessage(),data.toArray());
                    }
                }catch (Throwable e){
                    rmsLogService.error(map.getSiteId(),"地图校验[{}]异常{}!",abstractMapService.getClass().getName(),Util.getExceptionInfo(e));
                }

            }
            //map.checkRollerStation();
            //新增标记
            Map<String,ScopeInfo> scopeInfoMap = map.getRouteMap();
            Map<String,Scope> scopeMap = new HashMap<>();
            if(!CollectionUtils.isEmpty(scopeInfoMap)){
                for(ScopeInfo scopeInfo : scopeInfoMap.values()){
                    Scope scope = new Scope();
                    scope.setCode(scopeInfo.getCode());
                    scope.setName(scopeInfo.getName());
                    scopeMap.put(scopeInfo.getCode(),scope);
                }
                map.setScopeMap(scopeMap);
            }
            map.setLocalUpdateTime(LocalDateTime.now());
            MatrixMap mapReturn = matrixMapRepository.save(map);
            String mapId = mapReturn.getId();

            if(!CollectionUtils.isEmpty(scopeInfoMap)){
                for(ScopeInfo scopeInfo : scopeInfoMap.values()){
                    scopeInfo.setId(ScopeInfo.createId(mapId,scopeInfo.getCode()));
                    scopeInfo.setMapId(mapId);
                }
                map.setScopeMap(scopeMap);
            }
            if(!CollectionUtils.isEmpty(scopeInfoMap)){
                scopeRepository.saveAll(scopeInfoMap.values());
            }
            if(checkMatrixMapIsActive(mapReturn)){
                notifyMatrixMapRefreshed(mapReturn.getSiteId(), mapId,null, MapMemory.cachedSiteMapDTOMap.get(siteId).getMap());
            }
            addMapHistory(map);
            return mapReturn;
        }
        return null;
    }


    public void notifyActiveMapRefreshed(int siteId, String mapId) {

        //更新地图缓存
        //todo 多张地图激活
        MapMemory.siteMapMd5.remove(siteId);
        getCachedActiveMapBySiteIdAndMapId(siteId, mapId);
        Collection<AbstractMapService> abstractMapServices = SpringUtil.getBeansOfType(AbstractMapService.class);
        if (abstractMapServices != null) {
            for (AbstractMapService abstractMapService : abstractMapServices) {
                //通知地图变化
                try {
                    abstractMapService.noticeMapChanged(siteId);
                }catch (Exception e){
                    rmsLogService.error(siteId,"地图变化通知失败:{}",Util.getExceptionInfo(e));
                }
            }
        }
        //messagePub.sendMapChange(commonSiteMemory.getCachedMapDTO());
    }

    public void notifyMatrixMapRefreshed(int siteId, String mapId, String replaceMapId, Layout layout) {
        //更新地图缓存
        //todo 多张地图激活
        if(replaceMapId != null){
            Map<String,Cell> naviCellMap = layout.getNaviCellMap();
            Map<String,SysCell> sysCellMap = layout.getSysCellMap();
            if(naviCellMap != null){
                Iterator<String> naviIter = naviCellMap.keySet().iterator();
                while (naviIter.hasNext()){
                    String key = naviIter.next();
                    if(key.contains(replaceMapId)){
                        naviIter.remove();
                        naviCellMap.remove(key);
                    }
                }
            }
            if(sysCellMap != null){
                Iterator<String> sysIter = sysCellMap.keySet().iterator();
                while (sysIter.hasNext()){
                    String key = sysIter.next();
                    SysCell sysCell = sysCellMap.get(key);
                    if(sysCell != null){
                        sysCell.getCellMap().remove(replaceMapId);
                        if(CollectionUtils.isEmpty(sysCell.getCellMap())){
                            sysIter.remove();
                            sysCellMap.remove(key);
                        }
                    }
                }
            }
            MapMemory.matrixMaps.remove(replaceMapId);
        }
        if(mapId != null){
            Optional<MatrixMap> map = matrixMapRepository.findById(mapId);
            if (map.isPresent()) {
                MatrixMap matrixMap = JsonUtils.fromJson(JsonUtils.toJson(map.get()), MatrixMap.class);
                switchMatrixMapDTO(matrixMap,layout);
                MapMemory.matrixMaps.put(mapId,matrixMap);
                rmsLogService.debug(siteId, "Site[{}]加载子地图[{}]", siteId, mapId);
            }
        }
//        Collection<AbstractMapService> abstractMapServices = SpringUtil.getBeansOfType(AbstractMapService.class);
//        if (abstractMapServices != null) {
//            for (AbstractMapService abstractMapService : abstractMapServices) {
//                //通知地图变化
//                abstractMapService.noticeMapChanged(siteId);
//            }
//        }
        //messagePub.sendMapChange(commonSiteMemory.getCachedMapDTO());
    }


    /**
     * 地图删除
     *
     * @param id
     */
    public void deleteMap(String id) {
        if (id == null) {
            return;
        }
        Optional<MatrixMap> map = matrixMapRepository.findById(id);
        if (!map.isPresent()) {
            return;
        }
        //todo 删除和小车的绑定关系
        MatrixMap removeMap = map.get();
        Layout layout = null;
        if(checkMatrixMapIsActive(removeMap)){
            CachedSiteMapDTO cachedSiteMapDTO = MapMemory.cachedSiteMapDTOMap.get(removeMap.getSiteId());
            layout = cachedSiteMapDTO.getMap();
        }else{
            layout = layoutRepository.findById(removeMap.getId()).orElse(null);
        }

        if(layout != null){
            LogicMap logicMap = layout.getAreaList().get(removeMap.getAreaCode());
            if(logicMap.getMapList() != null){
                logicMap.getMapList().remove(id);
                layoutRepository.save(layout);
            }
        }
        MapMemory.matrixMaps.remove(id);
        matrixMapRepository.deleteById(id);

        //删除站点代理信息
        //wcsInformService.deleteStationProxy(removeMap.getSiteId(), id);

        addMapHistory(removeMap);
    }

    /**
     * 地图删除
     *
     * @param id
     */
    public void deleteSiteMap(String id) {
        if (id == null) {
            return;
        }
        Optional<Layout> map = layoutRepository.findById(id);
        if (!map.isPresent()) {
            return;
        }
        //todo 删除和小车的绑定关系
        Layout removeMap = map.get();
        CachedSiteMapDTO cachedSiteMapDTO = MapMemory.cachedSiteMapDTOMap.get(removeMap.getSiteId());
        if(cachedSiteMapDTO != null && cachedSiteMapDTO.getMap() != null && removeMap.getId().equals(cachedSiteMapDTO.getMap().getId())){
            MapMemory.cachedSiteMapDTOMap.remove(removeMap.getSiteId());
            MapMemory.siteMapMd5.remove(removeMap.getSiteId());
        }
        layoutRepository.deleteById(id);
        if(!CollectionUtils.isEmpty(removeMap.getAreaList())){
            for(LogicMap logicMap : removeMap.getAreaList().values()){
                if(logicMap.getMapList() != null){
                    for(String mapId : logicMap.getMapList().keySet()){
                        matrixMapRepository.deleteById(mapId);
                    }
                }
            }
        }
        //删除站点代理信息
        //wcsInformService.deleteStationProxy(removeMap.getSiteId(), id);

        //addMapHistory(removeMap);
        addLayoutHistory(removeMap);
    }

    public List<MapHistory> getMapHistory(Integer siteId, String mapId) {
        List<MapHistory> mapHistories = matrixMapHistoryRepository.findBySiteIdAndMapIdOrderByEditedDateDesc(siteId, mapId);
        if(!CollectionUtils.isEmpty(mapHistories)){
            for(MapHistory mapHistory : mapHistories){
                MatrixMap matrixMap = mapHistory.getMatrixMap();
                if(!StringUtils.isEmpty(mapHistory.getMatrixMapZip())){
                    try {
                        String zip = CompressionUtil.decompress(mapHistory.getMatrixMapZip());
                        matrixMap = Util.GSON.fromJson(zip,MatrixMap.class);
                    } catch (IOException e) {
                        e.printStackTrace();
                    }
                }
                mapHistory.setMatrixMap(matrixMap);
            }
        }
        return mapHistories;
    }

    public List<MapHistory> getMapHistoryExceptMap(Integer siteId, String mapId){
        List<MapHistory> mapHistories = matrixMapHistoryRepository.getBySiteIdAndMapIdOrderByEditedDateDesc(siteId,mapId);
        if(!CollectionUtils.isEmpty(mapHistories)){
            for(MapHistory mapHistory : mapHistories){
                MatrixMap matrixMap = mapHistory.getMatrixMap();
                if(!StringUtils.isEmpty(mapHistory.getMatrixMapZip())){
                    try {
                        String zip = CompressionUtil.decompress(mapHistory.getMatrixMapZip());
                        matrixMap = Util.GSON.fromJson(zip,MatrixMap.class);
                    } catch (IOException e) {
                        e.printStackTrace();
                    }
                }
                mapHistory.setMatrixMap(matrixMap);
            }
        }
        return mapHistories;
    }

    public MapHistory getMapHistory(String id){
        Optional<MapHistory> history = matrixMapHistoryRepository.findById(id);
        MapHistory mapHistory = history.orElse(null);
        if(mapHistory != null){
            MatrixMap matrixMap = mapHistory.getMatrixMap();
            if(!StringUtils.isEmpty(mapHistory.getMatrixMapZip())){
                try {
                    String zip = CompressionUtil.decompress(mapHistory.getMatrixMapZip());
                    matrixMap = Util.GSON.fromJson(zip,MatrixMap.class);

                } catch (IOException e) {
                    e.printStackTrace();
                }
            }

            mapHistory.setMatrixMap(matrixMap);
        }
        return mapHistory;
    }

    public void addMapHistory(MatrixMap map) {
        try {
            MapHistory mapHistory = new MapHistory();
            mapHistory.setSiteId(map.getSiteId());
            mapHistory.setEVer(map.getEVer());
            mapHistory.setMVer(map.getMVer());
            mapHistory.setMapId(map.getId());
            mapHistory.setMatrixMapZip(CompressionUtil.compress(Util.GSON.toJson(map)));
            Long count = matrixMapHistoryRepository.countBySiteIdAndMapId(map.getSiteId(),map.getId());
            mapHistory.setHistoryVersion(String.format("%04d", count+1));
            matrixMapHistoryRepository.save(mapHistory);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public void addLayoutHistory(Layout layout) {
        try {
            LayoutHistory mapHistory = new LayoutHistory();
            mapHistory.setSiteId(layout.getSiteId());
            mapHistory.setMapId(layout.getId());
            mapHistory.setLayoutZip(CompressionUtil.compress(Util.GSON.toJson(layout)));
            Long count = layoutHistoryRepository.countBySiteIdAndMapId(layout.getSiteId(),layout.getId());
            mapHistory.setHistoryVersion(String.format("%04d", count+1));
            layoutHistoryRepository.save(mapHistory);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public Layout getActiveMapBySiteId(Integer siteId) {
        return layoutRepository.getActiveMapBySite(siteId,true);
    }

    public Layout getCachedActiveMapBySiteId(Integer siteId) {
         CachedSiteMapDTO mapDTO = MapMemory.cachedSiteMapDTOMap.get(siteId);
        if(mapDTO == null){
            Layout layout = getActiveMapBySiteId(siteId);
            if(layout == null){
                return null;
            }
            return getCachedActiveMapBySiteIdAndMapId(siteId, layout.getId());
        }
        return mapDTO.getMap();
    }



    public Map<Integer, CachedSiteMapDTO> getAllActiveMap() {
        List<Layout> mapList = layoutRepository.findByActiveFlag(true);
        Map<Integer, CachedSiteMapDTO> cachedActiveMaps = new HashMap<>();
        for (Layout layout : mapList) {
            CachedSiteMapDTO cachedSiteMapDTO = MapMemory.cachedSiteMapDTOMap.get(layout.getSiteId());
            if (cachedSiteMapDTO == null
                    || cachedSiteMapDTO.getMap() == null
                    || !layout.getId().equals(cachedSiteMapDTO.getMap().getId())) {
                // todo 初始内存
                notifyActiveMapRefreshed(layout.getSiteId(), layout.getId());
            }
            cachedActiveMaps.put(layout.getSiteId(),MapMemory.cachedSiteMapDTOMap.get(layout.getSiteId()));
        }
        return cachedActiveMaps;
    }

    /**
     * 获取缓存过的地图，性能高
     *
     * @param siteId
     * @return
     */
    public Layout getCachedActiveMapBySiteIdAndMapId(Integer siteId, String mapId) {
        if (siteId == null) {
            return null;
        }
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        CachedSiteMapDTO mapDTO = MapMemory.cachedSiteMapDTOMap.get(siteId);
        boolean needToReloadMap = false;
        if (mapDTO == null) {
            needToReloadMap = true;
        } else {
            String preMD5 = MapMemory.siteMapMd5.get(siteId);
            if (mapDTO.getMd5() == null || !mapDTO.getMd5().equals(preMD5)) {
                needToReloadMap = true;
            }
        }
        try {
            if (needToReloadMap) {
                //List<MatrixMap> maps = mapRepository.getActiveMapBySite(siteId, true);
                Optional<Layout> map = layoutRepository.findById(mapId);
                if (map.isPresent()) {
                    Layout layout = JsonUtils.fromJson(JsonUtils.toJson(map.get()), Layout.class);
                    List<StationDetail> stationDetails = stationDetailRepository.findBySiteIdAndMapId(siteId,mapId);
                    if(!CollectionUtils.isEmpty(stationDetails) && !CollectionUtils.isEmpty(layout.getAreaList())){
                        Map<String, Status> statusMap = stationDetails.stream().collect(Collectors.toMap(StationDetail::getStationCode,StationDetail::getStatus,(k1, k2)->k1));
                        for(LogicMap logicMap : layout.getAreaList().values()){
                            if(!CollectionUtils.isEmpty(logicMap.getStationList())){
                                for(Station station : logicMap.getStationList()){
                                    station.setStationStatus(statusMap.get(station.getCode()));
                                }
                            }
                        }
                    }
                    CachedSiteMapDTO cachedSiteMapDTO = new CachedSiteMapDTO(layout);
                    MapMemory.cachedSiteMapDTOMap.put(siteId,cachedSiteMapDTO);
                    MapMemory.siteMapMd5.put(siteId, cachedSiteMapDTO.getMd5());
                    List<String> mapDeviceId = new ArrayList<>();
                    if(!CollectionUtils.isEmpty(layout.getElevatorList())){
                        for(Elevator elevator : layout.getElevatorList()){
                            if(!CollectionUtils.isEmpty(elevator.getLogicLocations())){
                                for(Map.Entry<String, LogicLocation> entry : elevator.getLogicLocations().entrySet()){
                                    String areaCode = entry.getKey();
                                    LogicLocation location = entry.getValue();
                                    if(location != null && location.getAreaPoints() != null){
                                        Box3 box3 = LockCellUtil.buildBox(elevator.getCode(),location.getAreaPoints());
                                        String deviceId = Util.createId(siteId,areaCode,elevator.getCode());
                                        mapDeviceId.add(deviceId);
                                        commonSiteMemory.getDeviceSysMap().put(deviceId,box3);
                                    }
                                }
                            }
                        }
                    }
                    if(!CollectionUtils.isEmpty(layout.getAreaList())){
                        for(LogicMap logicMap : layout.getAreaList().values()){
                            List<AutomaticDoor> automaticDoors = logicMap.getAutomaticDoorList();
                            if(!CollectionUtils.isEmpty(automaticDoors)){
                                for(AutomaticDoor automaticDoor : automaticDoors){
                                    if(automaticDoor.getCode() != null && automaticDoor.getAreaPoints() != null){
                                        Box3 box3 = LockCellUtil.buildBox(automaticDoor.getCode(),automaticDoor.getAreaPoints());
                                        String deviceId = Util.createId(siteId,logicMap.getAreaCode(),automaticDoor.getCode());
                                        mapDeviceId.add(deviceId);
                                        commonSiteMemory.getDeviceSysMap().put(deviceId,box3);
                                    }
                                }
                            }
                            List<MapCharger> chargerCells = logicMap.getChargerList();
                            if(!CollectionUtils.isEmpty(chargerCells)){
                                Map<String,MapCharger> chargerMap = new HashMap<>();
                                for (MapCharger mapCharger : chargerCells) {
                                    chargerMap.put(mapCharger.getCode(), mapCharger);
                                }
                                logicMap.setChargerMap(chargerMap);
                            }
                            List<Station> stations = logicMap.getStationList();
                            if(!CollectionUtils.isEmpty(stations)){
                                Map<String,Station> stationMap = new HashMap<>();
                                for (Station station : stations) {
                                    stationMap.put(station.getCode(), station);
                                }
                                logicMap.setStationMap(stationMap);
                            }
                            List<RestCell> restCells = logicMap.getRestLocations();
                            if(!CollectionUtils.isEmpty(restCells)){
                                Map<String,RestCell> restCellMap = new HashMap<>();
                                List<ResourceGroup> resourceGroups = new ArrayList<>();
                                for(RestCell restCell : restCells){
                                    restCellMap.put(restCell.getCode(),restCell);
                                    if(!CollectionUtils.isEmpty(restCell.getRestLocations())){
                                        Map<String,CellAngle> cellAngleMap = new HashMap<>();
                                        for(CellAngle cellAngle : restCell.getRestLocations()){
                                            cellAngleMap.put(cellAngle.getLocationId(),cellAngle);
                                        }
                                        restCell.setRestLocationMap(cellAngleMap);
                                    }
                                    ResourceGroup resourceGroup = new ResourceGroup();
                                    resourceGroup.setCode(restCell.getCode());
                                    resourceGroup.setGroupName(restCell.getName());
                                    resourceGroup.setSiteId(siteId);
                                    resourceGroup.setSortType(restCell.getSortType());
                                    resourceGroup.setGroupType(ParamType.REST.toString());
                                    resourceGroups.add(resourceGroup);
                                }
                                logicMap.setRestLocationMap(restCellMap);
                                List<ResourceGroup> deleteResourceGroups = resourceGroupService.getResourceGroupByType(siteId,ParamType.REST.toString());
                                if(!CollectionUtils.isEmpty(deleteResourceGroups)){
                                    for(ResourceGroup resourceGroup : deleteResourceGroups){
                                        commonSiteMemory.deleteResourceGroupByCode(resourceGroup.getCode());
                                        resourceGroupService.deleteResourceGroup(resourceGroup);
                                    }
                                }
                                if(!CollectionUtils.isEmpty(resourceGroups)){
                                    resourceGroupService.saveResourceGroup(siteId,resourceGroups);
                                }


                            }
                            if(!CollectionUtils.isEmpty(logicMap.getMapList())){
                                for(LogicMapArea logicMapArea : logicMap.getMapList().values()){
                                    notifyMatrixMapRefreshed(siteId,logicMapArea.getId(),null,layout);
                                }
                            }
                        }
                    }
                    if(!CollectionUtils.isEmpty(commonSiteMemory.getDeviceSysMap())){
                        try {
                            commonSiteMemory.getDeviceSysMap().keySet().removeIf(key -> !mapDeviceId.contains(key));
                        }catch (Exception e){
                           rmsLogService.error(siteId,"地图重新加载刷新设备锁格异常:{}",Util.getExceptionInfo(e));
                        }
                    }
                    rmsLogService.debug(siteId, "Site[{}]重新加载地图[{}]，MD5[{}]", siteId,mapId,MapMemory.siteMapMd5.get(siteId));
                    return map.get();
                } else {
                    return null;
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
            rmsLogService.error(siteId, "Site[{}]重新加载地图，Exception[{}] : [{}]", siteId, e.getMessage(), JsonUtils.toJson(e));
            return null;
        }

        return mapDTO.getMap();
    }


    private MatrixMap switchMatrixMapDTO(MatrixMap matrixMap,Layout layout) {
        if(layout != null){
            List<Elevator> elevators = layout.getElevatorList();
            Map<String,String> elevatorLocations = new HashMap<>();
            if(!CollectionUtils.isEmpty(elevators)){
                for(Elevator elevator : elevators){
                    List<String> interiorLocations = elevator.getInteriorCell();
                    if(!CollectionUtils.isEmpty(interiorLocations)){
                        for(String locationId : interiorLocations){
                            elevatorLocations.putIfAbsent(locationId,elevator.getCode());
                        }
                    }
                }
            }
            Map<String,Cell> naviCellMap = layout.getNaviCellMap();
            Map<String,SysCell> sysCellMap = layout.getSysCellMap();
            Iterator<String> naviIter = naviCellMap.keySet().iterator();
            while (naviIter.hasNext()){
                String key = naviIter.next();
                if(key.contains(matrixMap.getId())){
                    naviIter.remove();
                    naviCellMap.remove(key);
                }
            }
            Iterator<String> sysIter = sysCellMap.keySet().iterator();
            while (sysIter.hasNext()){
                String key = sysIter.next();
                SysCell sysCell = sysCellMap.get(key);
                if(sysCell != null){
                    sysCell.getCellMap().remove(matrixMap.getId());
                    if(CollectionUtils.isEmpty(sysCell.getCellMap())){
                        sysIter.remove();
                        sysCellMap.remove(key);
                    }
                }
            }
            if(matrixMap.getCellMap() != null){
                for(Map.Entry<String,Cell> cellEntry : matrixMap.getCellMap().entrySet()){
                    Cell cell = cellEntry.getValue();
                    if(cell != null && (cell.getDisabled() == null || !cell.getDisabled())){
                        //导航点
                        cell.setAreaCode(matrixMap.getAreaCode());
                        String naviIdKey = cell.getNaviId();
                        naviCellMap.put(naviIdKey+"-"+matrixMap.getId(),cell);

                        //location
                        String locationId = cell.getLocationId();
                        SysCell sysCell = new SysCell();
                        sysCell.setLocationId(locationId);
                        sysCell.setX(cell.getX());
                        sysCell.setY(cell.getY());

                        SysCell old = sysCellMap.putIfAbsent(locationId,sysCell);
                        if(old != null){
                            boolean flag = true;
                            if(!old.getAreaCode().equals(sysCell.getAreaCode())){
                                flag = false;
                            }
                            sysCell = old;
                            if(!flag){
                                sysCell.setAreaCode(ParamType.ELEVATOR.toString());
                            }
                        }else{
                            sysCell.setAreaCode(cell.getAreaCode());
                        }
                        if(elevatorLocations.containsKey(locationId)){
                            sysCell.setElevatorCode(elevatorLocations.get(locationId));
                        }
                        Map<String,Cell> cellMap = sysCell.getCellMap();
                        cellMap.put(matrixMap.getId(),cell);
                        sysCellMap.put(locationId,sysCell);
                    }
                }
            }
        }
        if(!CollectionUtils.isEmpty(matrixMap.getScopeMap())){
            Map<String,ScopeInfo> scopeInfoMap = new HashMap<>();
            for(String scopeCode : matrixMap.getScopeMap().keySet()){
                String scopeId = ScopeInfo.createId(matrixMap.getId(),scopeCode);
                scopeRepository.findById(scopeId).ifPresent(scopeInfo -> scopeInfoMap.put(scopeInfo.getCode(), scopeInfo));
            }
            matrixMap.setRouteMap(scopeInfoMap);
        }
        return matrixMap;
    }

    /**
     * 获取内存子地图
     * @param mapId
     * @return
     */
    public MatrixMap getMemoryMatrixMap(String mapId){
        if(mapId == null){
            return null;
        }
        return MapMemory.matrixMaps.get(mapId);
    }

    public Map<String,MatrixMap> getAllMemoryMatrixMaps(){
        return MapMemory.matrixMaps;
    }

    public void activeMap(Layout map) {
        map.setActiveFlag(true);
        Layout cancelMap = layoutRepository.getActiveMapBySite(map.getSiteId(), true);
        Query searchQuery = new Query(Criteria.where("siteId").is(map.getSiteId()));
        Update update = new Update();
        update.set("activeFlag", false);
        update.set("updatedByUser", UserThreadLocalManager.getUserName());
        update.set("updateTime", LocalDateTime.now());
        mongoTemplate.updateMulti(searchQuery, update, Layout.class);
        Query searchQuery2 = new Query(Criteria.where("id").is(map.getId()));
        Update update2 = new Update();
        update2.set("activeFlag", true);
        update2.set("updatedByUser", UserThreadLocalManager.getUserName());
        update2.set("updateTime", LocalDateTime.now());
        mongoTemplate.updateMulti(searchQuery2, update2, Layout.class);

        Map<String, String> logicIdMap = new HashMap<>();
        // 急停配置信息更新
        if (null != map.getAreaList()) {
            List<EStop> emergencyStopList = new ArrayList<>();
            List<LArea> lAreas = new ArrayList<>();
            for (LogicMap logicMap : map.getAreaList().values()) {
                logicIdMap.put(logicMap.getAreaCode(), logicMap.getAreaCode());
                if (!CollectionUtils.isEmpty(logicMap.getEmergencyStopFixedList())) {
                    for (EStop eStop : logicMap.getEmergencyStopFixedList()) {
                        eStop.setMapId(map.getId());
                        //eStop.setLogicId(logicMap.getId());
                        eStop.setIsFixed(true);
                        emergencyStopList.add(eStop);
                    }
                }
                if(!CollectionUtils.isEmpty(logicMap.getLockAreaFixedList())){
                    for(LArea lArea : logicMap.getLockAreaFixedList()){
                        lArea.setMapId(map.getId());
                        //lArea.setLogicId(logicMap.getId());
                        lArea.setIsFixed(true);
                        if (null == lArea.getAreaType()) {
                            lArea.setAreaType(EStopType.Area);
                        }
                        lAreas.add(lArea);
                    }
                }
            }
            if (!CollectionUtils.isEmpty(emergencyStopList)) {
                eStopService.saveMapEStop(map.getSiteId(), map.getId(), emergencyStopList, true);
            }
            if (CollectionUtils.isEmpty(lAreas)){
                lAreaService.saveMapLArea(map.getSiteId(), map.getId(), lAreas, true);
            }
        }
        // 更新锁格信息
        if (null != GlobalMemory.geometricSysMap) {
            Iterator<Map.Entry<String, GeometricSys3>> entryIterator = GlobalMemory.geometricSysMap.entrySet().iterator();
            while (entryIterator.hasNext()) {
                Map.Entry<String, GeometricSys3> entry = entryIterator.next();
                String siteKey = map.getSiteId() + Constant.HYPHEN;
                if (null != entry.getKey() && entry.getKey().contains(siteKey)) {
                    String logicIdKey = entry.getKey().replace(siteKey, "");
                    if (!logicIdMap.containsKey(logicIdKey)) {
                        entryIterator.remove();
                    }
                }
            }
        }
        //清除子地图和路线内存
        notifyActiveMapRefreshed(map.getSiteId(), map.getId());
        if (cancelMap != null) {
            cancelMap.setActiveFlag(false);
            //addMapHistory(cancelMap);
        }
        //addMapHistory(map);
        // List<Map> maps = mapRepository.getSiteMapIdList(map.getSiteId());

        //    maps.forEach((item)->{
        //      if(item.getId().equals(map.getId())){
        //        item.setActiveFlag(true);
        //      }else{
        //        item.setActiveFlag(false);
        //      }
        //
        //    });
        //    mapRepository.save(maps);
    }

    /**
     * 任务获取当前使用的mapScope
     * @param siteId
     * @param mapScopeCode
     * @param mapId
     * @return
     */
    public String getScopeCode(Integer siteId, String mapScopeCode, VehicleInfo vehicleInfo, String mapId){
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        if(StringUtils.isEmpty(mapScopeCode) || Constant.DEFAULT.equals(mapScopeCode)){
            //查看小车类型是否有绑定路线
            MatrixMap matrixMap = MapMemory.matrixMaps.get(mapId);
            if(matrixMap == null){
                return null;
            }
            Map<String,Scope> scopeMap = matrixMap.getScopeMap();
            if(!CollectionUtils.isEmpty(scopeMap)){
                List<ResourceGroup> resourceGroups = commonSiteMemory.getBindResourceGroupsByCode(vehicleInfo.getVehicleType(), ParamType.SCOPE.toString());
                if(!CollectionUtils.isEmpty(resourceGroups)){
                    for(ResourceGroup resourceGroup : resourceGroups){
                        if(!CollectionUtils.isEmpty(resourceGroup.getMembers())){
                            for(String scopeCode : resourceGroup.getMembers()){
                                if(scopeMap.containsKey(scopeCode)){
                                    return scopeCode;
                                }
                            }
                        }
                    }
                }
                List<ResourceGroup> scopeGroup = commonSiteMemory.getBindResourceGroups(ParamType.VEHICLE.toString(),vehicleInfo.getId(),ParamType.SCOPE.toString());
                if(!CollectionUtils.isEmpty(scopeGroup)){
                    for(ResourceGroup scopeCodeGroup : scopeGroup){
                        if(!CollectionUtils.isEmpty(scopeCodeGroup.getMembers())){
                            for(String scopeCode : scopeCodeGroup.getMembers()){
                                if(scopeMap.containsKey(scopeCode)){
                                    return scopeCode;
                                }
                            }
                        }
                    }
                }
            }
        }
        if(StringUtils.isEmpty(mapScopeCode)){
            mapScopeCode = Constant.DEFAULT;
        }
        return mapScopeCode;
    }

    public boolean checkMatrixMapIsActive(MatrixMap matrixMap){
        if(matrixMap == null){
            return false;
        }
        Integer siteId = matrixMap.getSiteId();
        if(MapMemory.cachedSiteMapDTOMap.get(siteId) != null){
            Layout layout = MapMemory.cachedSiteMapDTOMap.get(siteId).getMap();
            if(layout.getAreaList() != null && layout.getAreaList().get(matrixMap.getAreaCode()) != null){
                LogicMap logicMap = layout.getAreaList().get(matrixMap.getAreaCode());
                return logicMap.getMapList() != null && logicMap.getMapList().get(matrixMap.getId()) != null;
            }
        }
        return false;
    }

    public MatrixMap getVehicleLocationMap(VehicleModel vehicleModel, SysCell sysCell){
        if(!CollectionUtils.isEmpty(vehicleModel.getSupportMapIds()) && sysCell != null && sysCell.getCellMap() != null){
            for(String mapId : vehicleModel.getSupportMapIds()){
                if(sysCell.getCellMap().containsKey(mapId)){
                    return getMemoryMatrixMap(mapId);
                }
            }
        }
        return null;
    }

    //获取地图类型
    public Map<String,MatrixModel> findAllMatrixModel(){
        Map<String,MatrixModel> matrixModelMap = new HashMap<>();
        for(MatrixModel model : GlobalMemory.matrixModelMap.values()){
            if(model.getKey() != null){
                String trans = i18nService.getValueFromI18n(model.getKey());
                if(trans == null || trans.equals(model.getKey())){
                    trans = model.getName();
                }
                if(trans == null){
                    trans = model.getKey();
                }
                model.setName(trans);
            }
            matrixModelMap.put(model.getCode(),model);
        }
        List<MatrixModel> matrixModels = matrixModelRepository.findAll();
        for(MatrixModel model : matrixModels){
            if(model.getKey() != null){
                String trans = i18nService.getValueFromI18n(model.getKey());
                if(trans == null || trans.equals(model.getKey())){
                    trans = model.getName();
                }
                if(trans == null){
                    trans = model.getKey();
                }
                model.setName(trans);
            }
            matrixModelMap.put(model.getCode(), model);
        }
        return matrixModelMap;
    }

    public MatrixModel saveMatrixModel(MatrixModel matrixModel){
        if(matrixModel.getCode() != null){
            return matrixModelRepository.save(matrixModel);
        }
        return null;
    }

    public List<MatrixModel> saveMatrixModels(List<MatrixModel> matrixModels){
        List<MatrixModel> results = new ArrayList<>();
        if(!CollectionUtils.isEmpty(matrixModels)){
            for(MatrixModel model : matrixModels){
                MatrixModel result = saveMatrixModel(model);
                if(result != null){
                    results.add(result);
                }
            }
        }
        return results;
    }

    public void deleteMatrixModels(List<String> codes){
        for(String code : codes){
            matrixModelRepository.deleteById(code);
        }
    }
}
