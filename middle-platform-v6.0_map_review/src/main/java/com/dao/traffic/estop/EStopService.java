package com.dao.traffic.estop;

import com.dao.collision3.Geometric.GeometricSys3;
import com.dao.collision3.model.Box3;
import com.dao.collision3.util.LockUtils;
import com.dao.common.PropertyKey;
import com.dao.common.ResultCode;
import com.dao.common.dto.PageResponseDTO;
import com.dao.common.exception.RMSException;
import com.dao.common.log.RMSLogService;
import com.dao.entity.lock.LockCell;
import com.dao.entity.vehicle.VehicleInfo;
import com.dao.common.annotation.LazyInjectOnce;
import com.dao.matrixMap.MatrixMapService;
import com.dao.matrixMap.entity.Layout;
import com.dao.matrixMap.entity.SysCell;
import com.dao.memory.CommonSiteMemory;
import com.dao.memory.CommonSiteMemoryManager;
import com.dao.template.service.FormTemplateService;
import com.dao.traffic.PathActionTask;
import com.dao.traffic.TrafficGeometricService;
import com.dao.traffic.estop.entity.EStop;
import com.dao.traffic.estop.entity.EStopLog;
import com.dao.traffic.estop.entity.EStopType;
import com.dao.traffic.estop.entity.LogType;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections.CollectionUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
@Slf4j
public class EStopService {

    private RMSLogService rmsLogService;

    @Autowired
    void initLog(RMSLogService rmsLogService) {
        rmsLogService.setLog(log);
        this.rmsLogService = rmsLogService;
    }

    @Autowired
    private EStopRepository eStopRepository;

    @Autowired
    private MongoTemplate mongoTemplate;

    @Autowired
    private CommonSiteMemoryManager commonSiteMemoryManager;

    @Autowired
    private EStopLogRepository eStopLogRepository;

    @Autowired
    private FormTemplateService formTemplateService;

    @LazyInjectOnce
    private TrafficGeometricService trafficGeometricService;

    @LazyInjectOnce
    private MatrixMapService matrixMapService;


    /**
     * 保存急停操作日志
     *
     * @param siteId
     * @param eStop
     * @param logType
     * @param user
     */
    public void saveEStopLog(Integer siteId, EStop eStop, LogType logType, String user) {
        if (null != eStop) {
            EStopLog eStopLog = new EStopLog();
            if (null != eStop) {
                eStopLog.setCode(eStop.getCode());
                eStopLog.setAreaCode(eStop.getAreaCode());
                eStopLog.setGroup(eStop.getGroup());
                eStopLog.setMapId(eStop.getMapId());
            }
            eStopLog.setLogType(logType);
            eStopLog.setSiteId(siteId);
            eStopLog.setOperator(user);
            eStopLogRepository.save(eStopLog);
        }
    }

    /**
     * 查询急停操作日志
     *
     * @param siteId
     * @param pageParamBaseDTO
     *
     */
    public PageResponseDTO<EStopLog> getEStopLogs(Integer siteId, EStopPageParamDTO pageParamBaseDTO) {
        if (!pageParamBaseDTO.pageSizeCheck()) {
            throw new RMSException(ResultCode.FAILED.getCode(), "wcs.RMSException.page.pageSizeParamError");
        }
        if (null == pageParamBaseDTO.getStartTime()) {
            pageParamBaseDTO.setStartTime(LocalDateTime.now().plusDays(-30));
        }
        if (null == pageParamBaseDTO.getEndTime()) {
            pageParamBaseDTO.setEndTime(LocalDateTime.now().plusDays(1));
        }
        Pageable pageable = PageRequest.of(pageParamBaseDTO.getCurrent() - 1, pageParamBaseDTO.getSize());
        Query query = new Query();
        //动态拼接查询条件
        if (!StringUtils.isEmpty(pageParamBaseDTO.getOperator())){
//            Pattern pattern = Pattern.compile("^.*" + pageParamBaseDTO.getOperator() + ".*$", Pattern.CASE_INSENSITIVE);
//            query.addCriteria(Criteria.where("operator").regex(pattern));
            query.addCriteria(Criteria.where("operator").is(pageParamBaseDTO.getOperator()));
        }
        if (!StringUtils.isEmpty(pageParamBaseDTO.getCode())){
            query.addCriteria(Criteria.where("code").is(pageParamBaseDTO.getCode()));
        }
        if (pageParamBaseDTO.getStartTime() != null){
            query.addCriteria(Criteria.where("logTime").gte(pageParamBaseDTO.getStartTime()).lte(pageParamBaseDTO.getEndTime()));
        } else {
            query.addCriteria(Criteria.where("logTime").lte(pageParamBaseDTO.getStartTime()));
        }
        //计算总数
        Long total = mongoTemplate.count(query, EStopLog.class);

        //查询结果集
        List<EStopLog> eStopLogList = mongoTemplate.find(query.with(pageable), EStopLog.class);

        Integer totalPage;
        if (total % pageParamBaseDTO.getSize() == 0) {
            totalPage = total.intValue() / pageParamBaseDTO.getSize();
        } else {
            totalPage = total.intValue() / pageParamBaseDTO.getSize() + 1;
        }


//        Page<EStopLog> pageEStopLog = eStopLogRepository.findAllBysiteIdAndLogTimeBetween(siteId, pageParamBaseDTO.getStartTime(),pageParamBaseDTO.getEndTime() , pageable);
//        Page<EStopLog> pageEStopLog = eStopLogRepository.findAllBysiteIdAndOperatorAndCodeAndLogTimeBetween(siteId,
//                pageParamBaseDTO.getOperator(), pageParamBaseDTO.getCode(),pageParamBaseDTO.getStartTime(),pageParamBaseDTO.getEndTime() , pageable);

        PageResponseDTO<EStopLog> pageResponseData = new PageResponseDTO<>();
//        pageResponseData.setContent(pageEStopLog.getContent(), pageParamBaseDTO.getCurrent(), pageEStopLog.getSize(), Long.valueOf(pageEStopLog.getTotalElements()).intValue(), pageEStopLog.getTotalPages());
        pageResponseData.setContent(eStopLogList, pageParamBaseDTO.getCurrent(), pageable.getPageSize(), total.intValue(), totalPage);
        return pageResponseData;
    }

    /**
     * 查询地图的紧急停止配置信息
     * @param mapId
     * @return
     */
    public List<EStop> getEStops(String mapId) {
        return eStopRepository.findAllByMapId(mapId);
    }

//    /**
//     * 查询服务器切换历史
//     */
//    public List<HaServerChange> getHaServerChange() {
//        Criteria criteria = new Criteria();
//        Query query = Query.query(criteria);
//        query.skip(0).limit(100).with(Sort.by(Sort.Direction.DESC, "lockTime"));
//        List<HaServerChange> haServerChanges = mongoTemplate.find(query, HaServerChange.class);
//        return haServerChanges;
//    }

    /**
     * 内存急停配置信息
     *
     * @param siteId
     * @return
     */
    public List<EStop> getActiveEStopsByType(Integer siteId, EStopType eStopType) {

        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        Map<String, EStop> eStopMap = commonSiteMemory.getEStopMap();
        if (null != eStopMap && null != eStopMap.values()) {
            if (null == eStopType) {
                return eStopMap.values().stream().filter(eStop -> eStop.isActivated()).collect(Collectors.toList());
            } else {
                List<EStop> eStops = eStopMap.values().stream().filter(
                        eStop -> eStopType.equals(eStop.getEstopType()) && eStop.isActivated()).collect(Collectors.toList());
                return eStops;
            }
        } else {
            return null;
        }
    }

    /**
     * 内存急停配置信息
     *
     * @param siteId
     * @return
     */
    public List<EStop> getActiveEStops(Integer siteId) {
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        Map<String, EStop> eStopMap = commonSiteMemory.getEStopMap();
        if (null != eStopMap) {
            return eStopMap.values().stream().filter(eStop -> eStop.isActivated()).collect(Collectors.toList());
        } else {
            return null;
        }
    }

    /**
     * 内存急停配置信息
     *
     * @param siteId
     * @param code
     * @return
     */
    public EStop getActiveEStopsByCode(Integer siteId, String code) {
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        Map<String, EStop> eStopMap = commonSiteMemory.getEStopMap();
        if (null != eStopMap) {
            return eStopMap.get(code);
        } else {
            return null;
        }
    }

    /**
     * 保存急停配置信息
     *
     * @param eStop
     * @return
     */
    public EStop saveEStop(EStop eStop) {
        eStop = eStopRepository.save(eStop);
        if (null != eStop.getSiteId()) {
            CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(eStop.getSiteId());
            if (null != commonSiteMemory) {
                if (eStop.isActivated()) {
                    if (EStopType.Area.equals(eStop.getEstopType())) {
                        eStop.setEStopLocationIds(getEStopCellIds(eStop.getSiteId(), eStop));
                    }
                    commonSiteMemory.saveEStop(eStop.getCode(), eStop);
                } else {
                    commonSiteMemory.removeEStop(eStop.getCode());
                }
            }
        }
        return eStop;
    }

    /**
     * 获取急停区域影响的CellId
     *
     * @param siteId
     * @param eStop
     * @return
     */
    private List<String> getEStopCellIds(Integer siteId, EStop eStop) {
        int eStopDistance = formTemplateService.getParamValue(siteId, PropertyKey.DEFAULT, "eStopDistance", 500);
        if (null != siteId && null != eStop && EStopType.Area.equals(eStop.getEstopType())) {

            List<String> locationIdInEStopList = new ArrayList<>();
            Layout layout = matrixMapService.getCachedActiveMapBySiteId(siteId);
            // 获取中心点的XY 左上角
            int x = eStop.getX();
            int y = eStop.getY();
            SysCell sysCell = layout.getSysCellMap().get(eStop.getLocationId());
            if (null != eStop.getAreaCode() && null != sysCell) {
                // 长度宽度不为空，按照矩形计算影响到的点位
                if (null != eStop.getXlength() && null != eStop.getYlength()) {
                    //计算矩形横坐标的最小最大值
//                    int minX = x - eStop.getXlength()/2 - eStopDistance;
//                    int maxX = x + eStop.getXlength()/2 + eStopDistance;
                    int minX = x - eStopDistance;
                    int maxX = x + eStop.getXlength() + eStopDistance;
                    //计算矩形纵坐标的最小最大值
//                    int minY = y - eStop.getYlength()/2 - eStopDistance;
//                    int maxY = y + eStop.getYlength()/2 + eStopDistance;
                    int minY = y - eStop.getYlength() - eStopDistance;
                    int maxY = y + eStopDistance;
                    if (null != layout.getSysCellMap()) {
                        for (Map.Entry<String, SysCell> entry : layout.getSysCellMap().entrySet()) {
                            if (null != entry) {
                                SysCell cell = entry.getValue();
                                if (null != cell && cell.getAreaCode().equals(eStop.getAreaCode())) {
                                    if (cell.getX().intValue() < minX || cell.getX().intValue() > maxX) {
                                        continue;
                                    }
                                    if (cell.getY().intValue() < minY || cell.getY().intValue() > maxY) {
                                        continue;
                                    }
                                    locationIdInEStopList.add(cell.getLocationId());
                                }
                            }
                        }
                    }
                }
                // 半径不为空，按照圆形计算影响到的点位
                if (null != eStop.getR()) {
                    int safeDistance = eStop.getR() + eStopDistance;
                    for (Map.Entry<String, SysCell> entry : layout.getSysCellMap().entrySet()) {
                        if (null != entry) {
                            SysCell cell = entry.getValue();
                            if (null != cell && null != cell.getX() && null != cell.getY() && cell.getAreaCode().equals(eStop.getAreaCode())) {
                                double xSide =  Double.valueOf(cell.getX() -x);
                                double ySide =  Double.valueOf(cell.getY() -y);
                                int distance = Double.valueOf(Math.sqrt(Math.pow(xSide, 2) + Math.pow(ySide, 2))).intValue();
                                if (distance >= safeDistance) {
                                    locationIdInEStopList.add(cell.getLocationId());
                                }
                            }
                        }
                    }
                }
            }
            return locationIdInEStopList;
        }
        return null;
    }

    /**
     * 批量保存急停配置信息
     *
     * @param eStops
     * @return
     */
    public List<EStop> saveEStopList(List<EStop> eStops) {
        if (CollectionUtils.isNotEmpty(eStops)) {
            eStops = eStopRepository.saveAll(eStops);
            for (EStop eStop : eStops) {
                if (null != eStop.getSiteId()) {
                    CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(eStop.getSiteId());
                    if (null != commonSiteMemory) {
                        if (eStop.isActivated()) {
                            commonSiteMemory.saveEStop(eStop.getCode(), eStop);
                        } else {
                            commonSiteMemory.removeEStop(eStop.getCode());
                        }
                    }
                }
            }
        }
        return eStops;
    }

    /**
     * 地图保存急停配置信息
     *
     * @param siteId
     * @param mapId
     * @param eStops
     */
    public void saveMapEStop(Integer siteId, String mapId, List<EStop> eStops, boolean isActiveMap) {
        if (CollectionUtils.isNotEmpty(eStops)) {
            CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
            if (null != commonSiteMemory) {
                List<String> codes = new ArrayList<>();
                for (EStop eStop : eStops) {
                    eStop.setSiteId(siteId);
                    eStop.setMapId(mapId);
                    codes.add(eStop.getCode());
                    EStop memoryEStop = commonSiteMemory.getEStop(eStop.getCode());
                    if (null != memoryEStop) {
                        eStop.setActivated(memoryEStop.isActivated());
                    }
                    eStop.setIsSafe(false);
                    eStop.setSendStopMsg(false);
                    eStop.setEStopLocationIds(getEStopCellIds(siteId, eStop));
                    if (isActiveMap) {
                        commonSiteMemory.saveEStop(eStop.getCode(), eStop);
                    } else  {
                        commonSiteMemory.removeEStop(eStop.getCode());
                    }
                    eStopRepository.save(eStop);
                }
                Map<String, EStop>  eStopMap = commonSiteMemory.getEStopMap();
                if (null != eStopMap) {
                    List<String> fixedCodes = new ArrayList<>();
                    for (EStop e: eStopMap.values()) {
                        if (null != e && null != e.getIsFixed() && e.getIsFixed() && !codes.contains(e.getCode())) {
                            fixedCodes.add(e.getCode());
                        }
                        if (!mapId.equals(e.getMapId())) {
                            commonSiteMemory.removeEStop(e.getCode());
                        }
                    }
                    for (String removeCode : fixedCodes) {
                        commonSiteMemory.removeEStop(removeCode);
                    }
                }
                List<EStop> eStopList = eStopRepository.findAllByMapId(mapId);
                if (CollectionUtils.isNotEmpty(eStopList)) {
                    List<String> fixedCodes = new ArrayList<>();
                    for (EStop dbEStop: eStopList) {
                        if (null != dbEStop && null != dbEStop.getIsFixed() && dbEStop.getIsFixed() && !codes.contains(dbEStop.getCode())) {
                            fixedCodes.add(dbEStop.getCode());
                        }
                    }
                    for (String removeCode : fixedCodes) {
                        removeEStop(siteId,  removeCode);
                    }
                }
            }
        } else {
            List<EStop> eStopList = eStopRepository.findAllByMapId(mapId);
            if (CollectionUtils.isNotEmpty(eStopList)) {
                List<String> fixedCodes = new ArrayList<>();
                for (EStop dbEStop: eStopList) {
                    removeEStop(siteId,  dbEStop.getCode());
                }
            }
        }
    }

    /**
     * 根据code获取急停配置信息
     *
     * @param code
     * @return
     */
    public EStop getEStopByCode(String code) {
        return eStopRepository.findById(code).get();
    }

    /**
     * 删除急停配置信息
     *
     * @param siteId
     * @param eStopCode
     * @return
     */
    public void removeEStop(Integer siteId, String eStopCode) {

        eStopRepository.deleteById(eStopCode);
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        commonSiteMemory.removeEStop(eStopCode);
    }

    /**
     * 检查路径是否碰撞紧急停止区
     *
     * @param siteId
     * @param vehicleCode
     * @param vehicleType
     * @param pathActions
     * @return 碰撞点位列表
     */
    /*public List<Integer> checkPath(Integer siteId, String vehicleCode, String vehicleType, List<PathAction> pathActions) {
        if (CollectionUtils.isNotEmpty(pathActions)) {
            List<Integer> conflictCells = null;
            GeometricSys geometricSys = trafficLockService.getGeometricSys(siteId, 0, null);

            RCSTaskStatusDTO rcsTaskStatusDTO = memoryCacheService.getVehicleRcsTaskStatus(siteId,vehicleCode);
            List<EStop> eStops = getActiveEStopsByType(siteId, EStopType.Area);
            for (PathAction pathAction : pathActions) {
                LockedCell lockedCell = trafficLockService.getLockedCellByPathAction(pathAction, BoxAction.NORMAL, vehicleCode, geometricSys, null, false, vehicleType);
                List<LockedCell> lockedCellList = Arrays.asList(lockedCell);
                boolean isIntersect = trafficLockService.isCellIntersectEStop(geometricSys, lockedCellList, siteId, rcsTaskStatusDTO);
                if (isIntersect) {
                    if (null == conflictCells) {
                        conflictCells = new ArrayList<>();
                    }
                    conflictCells.add(pathAction.getLocationId());
                }
            }
            return conflictCells;
        } else {
            return null;
        }
    }*/

    /**
     * 检查锁格和当前启用的急停区域有碰撞的小车
     *
     * @param siteId
     * @param eStop
     *
     * @return 碰撞车辆列表
     */
    public Map<String, PathActionTask> getActiveEStopsVehicles(Integer siteId, EStop eStop, Map<String, PathActionTask> pathActionTaskMap,
                                                               CommonSiteMemory commonSiteMemory) {
        Map<String, PathActionTask > vehicleUniqueIds = new HashMap<>();
        if (null != eStop) {
            if (EStopType.Site.equals(eStop.getEstopType())) {
                if (null != pathActionTaskMap) {
                    Iterator<Map.Entry<String, PathActionTask>> entrySet = pathActionTaskMap.entrySet().iterator();
                    while (entrySet.hasNext()) {
                        Map.Entry<String, PathActionTask> entry = entrySet.next();
                        vehicleUniqueIds.put(entry.getKey(), pathActionTaskMap.get(entry.getKey()));
                    }
                }
            }
            if (EStopType.Logic.equals(eStop.getEstopType()) && null != eStop.getAreaCode()) {
                Map<String, VehicleInfo> vehicleInfoMap = commonSiteMemory.getVehicleInfoMap();
                if (null != vehicleInfoMap) {
                    Iterator<Map.Entry<String, VehicleInfo>> entrySet = vehicleInfoMap.entrySet().iterator();
                    while (entrySet.hasNext()) {
                        Map.Entry<String, VehicleInfo> entry = entrySet.next();
                        if (null != entry &&  null != entry.getValue() && eStop.getAreaCode().equals(entry.getValue().getAreaCode())) {
                            vehicleUniqueIds.put(entry.getKey(), pathActionTaskMap.get(entry.getKey()));
                        }
                    }
                }
            }
            if (EStopType.Area.equals(eStop.getEstopType()) && null != eStop.getAreaCode()) {
                GeometricSys3 geometricSys = trafficGeometricService.getGeometricSys(siteId, eStop.getAreaCode());
                List<LockCell> lockedCells = geometricSys.getAllLockedCells();
                if (null != lockedCells) {
                    Box3 box2 = new Box3(eStop.getLockedCellByEStopType());
                    box2.initVertexes();
                    for (LockCell lockCell : lockedCells) {
                        Box3 box1 = new Box3(lockCell);
                        box1.initVertexes();
                        boolean isIntersect = LockUtils.isShapeIntersect(box1, box2);
                        if (isIntersect) {
                            vehicleUniqueIds.put(lockCell.getVehicleUniqueId(), pathActionTaskMap.get(lockCell.getVehicleUniqueId()));
                        }
                    }
                }
            }
        }
        return vehicleUniqueIds;
    }

    /**
     * 检查锁格和当前启用的急停区域有碰撞的小车
     *
     * @param siteId
     *
     * @return 碰撞车辆列表
     */
    /*public List<String> getEStopVehicles(Integer siteId, EStop eStop) {
        if (null != eStop) {
            if (EStopType.Site.equals(eStop.getEstopType())) {
                Map<String, RCSTaskStatusDTO> rcsTaskStatusDTOMap = memoryCacheService.getTrafficRcsTaskStatusMap(siteId);
                if (null != rcsTaskStatusDTOMap) {
                    return new ArrayList<>(rcsTaskStatusDTOMap.keySet());
                }
            }
            if (EStopType.Logic.equals(eStop.getEstopType()) && null != eStop.getLogicId()) {
                Map<String, RCSTaskStatusDTO> rcsTaskStatusDTOMap = memoryCacheService.getTrafficRcsTaskStatusMap(siteId);
                if (null != rcsTaskStatusDTOMap) {
                    return rcsTaskStatusDTOMap.values().stream().filter(rcsTaskStatusDTO -> eStop.getLogicId().equals(rcsTaskStatusDTO.getCurrentLogicId())).map(rcsTaskStatusDTO -> rcsTaskStatusDTO.getVehicleCode()).collect(Collectors.toList());
                }
            }
            if (EStopType.Area.equals(eStop.getEstopType()) && null != eStop.getLogicId()) {
                GeometricSys geometricSys = trafficLockService.getGeometricSys(siteId, eStop.getLogicId(), null);
                Map<Integer, LockedCell> lockedCellMap = geometricSys.getLockedCellMap();
                if (null != lockedCellMap) {
                    List<String> vehicleUniqueIds = new ArrayList<>();
                    for (Map.Entry<Integer, LockedCell> entry : lockedCellMap.entrySet()) {
                        LockedCell lockedCell = entry.getValue();
                        boolean isIntersect = geometricSys.isCellsIntersect(lockedCell, eStop.getLockedCellByEStopType());
                        if (isIntersect) {
                            vehicleUniqueIds.add(lockedCell.getVehicleCode());
                        }
                    }
                    return vehicleUniqueIds;
                }
            }
        }
        return null;
    }*/
}
