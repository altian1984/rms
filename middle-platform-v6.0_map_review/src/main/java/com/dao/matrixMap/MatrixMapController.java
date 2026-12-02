package com.dao.matrixMap;


import com.dao.certificate.service.CertificateService;
import com.dao.certificate.service.SystemInfoService;
import com.dao.common.ResultCode;
import com.dao.common.SiteIdThreadLocalManager;
import com.dao.common.exception.RMSException;
import com.dao.common.log.RMSLogService;
import com.dao.interceptor.PassToken;
import com.dao.interceptor.UserThreadLocalManager;
import com.dao.matrixMap.dto.CachedSiteMapDTO;
import com.dao.matrixMap.dto.MapDTO;
import com.dao.matrixMap.entity.*;
import com.dao.matrixMap.entity.logic.LogicMap;
import com.dao.matrixMap.entity.logic.LogicMapArea;
import com.dao.memory.CommonSiteMemory;
import com.dao.memory.CommonSiteMemoryManager;
import com.dao.scene.custom.CustomTaskService;
import com.dao.task.entity.VehicleTask;
import com.dao.tasklog.LogLevel;
import com.dao.tasklog.LogType;
import com.dao.tasklog.TaskLogConstant;
import com.dao.tasklog.TaskLogService;
import com.dao.translate.I18nService;
import com.dao.util.AssertUtils;
import com.dao.util.Util;
import com.dao.vehicle.service.VehicleService;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections.CollectionUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;

import java.util.*;
import java.util.stream.Collectors;

/**
 * 新版地图接口
 */
@RestController
@Slf4j
@RequestMapping("/dao/matrixMap")
public class MatrixMapController {

    private static final int HEAVYDRIVEPATH = 1;

    private RMSLogService rmsLogService;

    @Autowired
    void initLog(RMSLogService rmsLogService) {
        rmsLogService.setLog(log);
        this.rmsLogService = rmsLogService;
    }

    @Autowired
    private MatrixMapService matrixMapService;

    @Autowired
    private CertificateService certificateService;

    @Autowired
    private I18nService i18nService;

    @Autowired
    private VehicleService vehicleService;

    @Autowired
    private CommonSiteMemoryManager commonSiteMemoryManager;

    @Autowired
    private TaskLogService taskLogService;

    @Autowired
    private CustomTaskService customTaskService;

    @Autowired
    private SystemInfoService systemInfoService;
    

    /**
     * 创建或覆盖子map（如果有穿mapId，并且存在，就直接覆盖）
     *
     * @param map
     * @return 返回map的id
     */
    @RequestMapping(name = "创建或覆盖地图", value = "saveMatrixMap", method = RequestMethod.POST)
    public Map<String, Object> saveMatrixMap(@RequestBody MatrixMap map) {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);

        List<Cell> cells = new ArrayList<>(map.getCellMap().values()).stream().filter(cell -> cell.getLocationId() == null).collect(Collectors.toList());
        if (cells.size() > 0) {
            return null;
        }
        MatrixMap saveMap = matrixMapService.saveMap(map,siteId);
        Map<String, Object> returnMap = new HashMap<>();
        returnMap.put("id", saveMap.getId());

        //获取当前site保存后的激活地图
        //如果是修改激活中的map 判断当前有没有任务 如果有执行中的任务 记录日志
//        if(MapMemory.cachedSiteMapDTOMap.get(siteId) != null){
//            SiteMap siteMap = MapMemory.cachedSiteMapDTOMap.get(siteId).getMap();
//            if(siteMap != null && siteMap.getLogicAreaList() != null && siteMap.getSiteId().equals(saveMap.getSiteMapId()) && siteMap.getLogicAreaList().get(saveMap.getAreaCode()) != null && siteMap.getLogicAreaList().get(saveMap.getAreaCode()).getMapList() != null && siteMap.getLogicAreaList().get(saveMap.getAreaCode()).getMapList().containsKey(saveMap.getId())) {
//                CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
//                List<VehicleTask> vehicleTasks = commonSiteMemory.getAllExecuteTaskList();
//                if(!CollectionUtils.isEmpty(vehicleTasks)){
//                    String finalActiveMapId = activeMapId;
//                    vehicleTasks.forEach(vehicleTask->{
//                        taskLogService.formatTaskLog(LogType.SYSTEM,vehicleTask.getTaskId(),vehicleTask.getCurrentVehicleCode(),vehicleTask.getVehicleType(),null,null,
//                                siteId, TaskLogConstant.UPDATE_MAP_EXIST_TASK_EXECUTING_LOG_ID,TaskLogConstant.UPDATE_MAP_EXIST_TASK_EXECUTING_LOG_NAME,null, UserThreadLocalManager.getUserName(), finalActiveMapId,null,null, LogLevel.INFO);
//                    });
//                }
//            }
//        }

        return returnMap;
    }

    /**
     * 地图删除
     *
     * @param id
     */
    @DeleteMapping("/deleteMatrixMap/{id}")
    public void deleteMatrixMap(@PathVariable("id") String id) {
        MatrixMap map = matrixMapService.findMapById(id);
        if (map != null) {
            matrixMapService.deleteMap(id);
        }
    }

    /**
     * 获取子地图
     * @param id
     * @return
     */
    @GetMapping("/getMatrixMap/{id}")
    public MatrixMap getMatrixMap(@PathVariable("id") String id) {
        return matrixMapService.findMapById(id);
    }

    /**
     * 获取地图区域子地图
     * @param layoutId
     * @param areaCode
     * @return
     */
    @GetMapping("/getMatrixMapByLayoutArea")
    public Map<String,MatrixMap> getMatrixMapBySiteMapArea(@RequestParam(required = false) String layoutId,@RequestParam(required = false) String areaCode) {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        return matrixMapService.getMatrixMapBySiteAndSiteMapArea(siteId,layoutId,areaCode);
    }

    /**
     * 获取地图区域子地图
     * @param layoutId
     * @param areaCode
     * @return
     */
    @GetMapping("/getMatrixMaps")
    public List<MapDTO> getMatrixMaps(@RequestParam(required = false) String layoutId, @RequestParam(required = false) String areaCode) {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        return matrixMapService.getMatrixMapBySiteAndSiteMapArea(siteId,layoutId,areaCode).values().stream().map(MapDTO::new).collect(Collectors.toList());
    }

    /**
     * 获取子地图的路线
     * @param mapId
     * @return
     */
    @GetMapping("/getMatrixMapScope")
    public Map<String,ScopeInfo> get(@RequestParam String mapId) {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        return matrixMapService.getMatrixMapScope(mapId);
    }

    @DeleteMapping("/deleteScope/{mapId}/{scopeCode}")
    public void deleteScope(@PathVariable("mapId") String mapId, @PathVariable("scopeCode") String scopeCode) {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        matrixMapService.deleteScope(mapId, scopeCode);
    }

    @PostMapping("/updateMatrixMapLayoutIdAndAreaCode")
    public void updateMatrixMapLayoutIdAndAreaCode(@RequestBody MatrixMap matrixMap) {
        matrixMapService.updateMatrixMapLayoutIdAndAreaCode(matrixMap.getId(),matrixMap.getLayoutId(),matrixMap.getAreaCode());
    }

    /**
     * 获取地图区域路线
     * @param layoutId
     * @param areaCode
     * @return
     */
    @GetMapping("/getScopes")
    @PassToken
    public Map<String,Map<String,ScopeInfo>> getScopes(@RequestParam String layoutId, @RequestParam String areaCode) {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        return matrixMapService.getMatrixMapScopes(layoutId,areaCode);
    }




    /**
     * 创建或覆盖map（如果有穿mapId，并且存在，就直接覆盖）
     *
     * @param layout
     * @return 返回map的id
     */
    @RequestMapping(name = "创建或覆盖地图", value = "saveSiteMap", method = RequestMethod.POST)
    public Map<String, Object> saveSiteMap(@RequestBody Layout layout) {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        layout.setSiteId(siteId);
        //先获取当前site保存前的激活地图
        Layout result = matrixMapService.getCachedActiveMapBySiteId(siteId);
        String activeMapId = null;
        if(result!=null){
            activeMapId = result.getId();
        }

        Layout saveMap = matrixMapService.saveSiteMap(layout);
        Map<String, Object> returnMap = new HashMap<>();
        returnMap.put("id", saveMap.getId());

        //获取当前site保存后的激活地图
        String updateMapId = saveMap.getId();
        //如果是修改激活中的map 判断当前有没有任务 如果有执行中的任务 记录日志
        if(!StringUtils.isEmpty(activeMapId) && !StringUtils.isEmpty(updateMapId) && activeMapId.equals(updateMapId)){
            CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
            List<VehicleTask> vehicleTasks = commonSiteMemory.getAllExecuteTaskList();
            if(!CollectionUtils.isEmpty(vehicleTasks)){
                String finalActiveMapId = activeMapId;
                vehicleTasks.forEach(vehicleTask->{
                    taskLogService.formatTaskLog(LogType.SYSTEM,vehicleTask.getTaskId(),vehicleTask.getCurrentVehicleCode(),vehicleTask.getVehicleType(),vehicleTask.getVehicleModel(),null,null,
                            siteId, TaskLogConstant.UPDATE_MAP_EXIST_TASK_EXECUTING_LOG_ID,TaskLogConstant.UPDATE_MAP_EXIST_TASK_EXECUTING_LOG_NAME,null, UserThreadLocalManager.getUserName(), finalActiveMapId,null,null, LogLevel.INFO);
                });
            }
        }
        return returnMap;
    }


    @RequestMapping(name = "激活地图", value = "/active", method = RequestMethod.POST)
    public void activeMap(@RequestBody Layout layout) {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        if (layout.getSiteId() != null && !layout.getSiteId().equals(siteId)) {
            throw new RMSException(ResultCode.FAILED.getCode(), "激活地图失败,地图site不匹配!");
        }
        layout.setSiteId(siteId);
        Layout result = matrixMapService.findSiteMapById(layout.getId());
        if(result == null){
            throw new RMSException(ResultCode.FAILED.getCode(), "激活地图失败,当前无地图!");
        }
        Map<Integer, CachedSiteMapDTO> mapDTOMap = matrixMapService.getAllActiveMap();
        int count = mapDTOMap.size();
        if(mapDTOMap.containsKey(siteId)){
            count = count - 1;
        }
//        LimitValidationDTO limitValidationDTO = null;
//        try {
//            limitValidationDTO = systemInfoService.checkMap(matrixMap,count);
//        } catch (Exception e) {
//            e.printStackTrace();
//        }
//        if(null != limitValidationDTO && !limitValidationDTO.isValid()){
//            throw new RMSException(ResultCode.FAILED.getCode(), limitValidationDTO.getMessage());
//        }
        matrixMapService.activeMap(layout);
    }


    @GetMapping(name = "获取当前site的激活地图", value = "/getActiveMap")
    public Layout getActiveMap() {
        try {
            Integer siteId = SiteIdThreadLocalManager.getSiteId();
            Layout layout = matrixMapService.getActiveMapBySiteId(siteId);
            if(layout != null && !org.springframework.util.CollectionUtils.isEmpty(layout.getAreaList())){
                for(LogicMap logicMap : layout.getAreaList().values()){
                    if(logicMap.getMapList() != null){
                        Map<String, LogicMapArea> logicMapAreaMap = logicMap.getMapList();
                        for(LogicMapArea logicMapArea : logicMapAreaMap.values()){
                            MatrixMap matrixMap = matrixMapService.findMapById(logicMapArea.getId());
                            if(matrixMap != null){
                                logicMapArea.setName(matrixMap.getName());
                                logicMapArea.setRouteMap(matrixMap.getScopeMap());
                            }
                        }
                    }
                }
                layout.setSysCellMap(matrixMapService.getCachedActiveMapBySiteId(siteId).getSysCellMap());
            }
            return layout;
        }catch (Exception e){
            throw new RMSException(ResultCode.FAILED.getCode(), Util.getExceptionInfo(e));
        }
    }

    @GetMapping("/getSiteMaps")
    public List<Layout> getSiteMaps() {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        return matrixMapService.getSiteMapIdList(siteId);
    }

    /**
     * 地图删除
     *
     * @param id
     */
    @DeleteMapping("/delete/{id}")
    public void deleteMap(@PathVariable("id") String id) {
        Layout map = matrixMapService.findSiteMapById(id);
        if (map != null) {
            matrixMapService.deleteSiteMap(id);
        }
    }

    /**
     * 替换添加子地图
     *
     * @param saveMapDTO
     */
    @RequestMapping(name = "替换添加子地图", value = "updateSiteMapSonMap", method = RequestMethod.POST)
    public Layout updateSiteMapSonMap(@RequestBody SaveMapDTO saveMapDTO) {
        return matrixMapService.updateMatrixMap(saveMapDTO);
    }

    @RequestMapping(name = "获取地图内存", value = "getCachedMap", method = RequestMethod.GET)
    public Layout getCachedMap() {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        return matrixMapService.getCachedActiveMapBySiteId(siteId);
    }

    @RequestMapping(name = "获取楼层地图内存", value = "getAreaCachedMap", method = RequestMethod.GET)
    public Map<String,MatrixMap> getAreaCachedMap(@RequestParam String areaCode) {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        Layout layout = matrixMapService.getCachedActiveMapBySiteId(siteId);
        Map<String,MatrixMap> matrixMaps = new HashMap<>();
        if(layout != null && layout.getAreaList() != null && layout.getAreaList().containsKey(areaCode)){
            LogicMap logicMap = layout.getAreaList().get(areaCode);
            for(String mapId : logicMap.getMapList().keySet()){
                MatrixMap matrixMap = matrixMapService.getMemoryMatrixMap(mapId);
                if(matrixMap != null){
                    matrixMaps.put(mapId,matrixMap);
                }
            }
        }
        return matrixMaps;
    }

    @RequestMapping(name = "获取地图类型", value = "getMatrixModels", method = RequestMethod.GET)
    public ResponseEntity<Map<String,MatrixModel>> getMatrixModels() {
        return new ResponseEntity<>(matrixMapService.findAllMatrixModel(), HttpStatus.OK);
    }

    @RequestMapping(name = "保存地图类型", value = "saveMatrixModel", method = RequestMethod.POST)
    public ResponseEntity<MatrixModel> saveMatrixModel(@RequestBody MatrixModel model) {
        return new ResponseEntity<>(matrixMapService.saveMatrixModel(model),HttpStatus.OK);
    }

    @RequestMapping(name = "保存地图类型", value = "saveMatrixModels", method = RequestMethod.POST)
    public ResponseEntity<List<MatrixModel>> saveMatrixModels(@RequestBody List<MatrixModel> models) {
        return new ResponseEntity<>(matrixMapService.saveMatrixModels(models),HttpStatus.OK);
    }

    @RequestMapping(name = "删除地图类型", value = "deleteMatrixModels", method = RequestMethod.POST)
    public void deleteMatrixModels(@RequestBody List<String> codes) {
        matrixMapService.deleteMatrixModels(codes);
    }
}