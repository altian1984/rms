package com.dao.station;

import com.dao.common.PageResponseData;
import com.dao.common.ResultCode;
import com.dao.common.SpringDataPageable;
import com.dao.common.exception.RMSException;
import com.dao.common.topic.WebHookTopic;
import com.dao.common.annotation.LazyInjectOnce;
import com.dao.translate.MessageConstant;
import com.dao.webhook.entity.WebHookMessage;
import com.dao.webhook.eventhanlder.RMSEventBus;
import com.google.common.collect.Lists;
import com.dao.common.Status;
import com.dao.common.lock.LockStationValue;
import com.dao.common.log.RMSLogService;
import com.dao.dto.base.vda5050.ActionParameter;
import com.dao.dto.base.vda5050.VehicleAction;
import com.dao.entity.action.ParamType;
import com.dao.entity.load.Load;
import com.dao.entity.model.VehicleModel;
import com.dao.entity.path.TaskStatus;
import com.dao.entity.resource.ResourceType;
import com.dao.entity.vehicle.Container;
import com.dao.entity.vehicle.VehicleInfo;
import com.dao.entity.vehicle.status.VehicleStatus;
import com.dao.interceptor.UserThreadLocalManager;
import com.dao.load.ContainerDTO;
import com.dao.load.LoadService;
import com.dao.load.VehicleContainerDTO;
import com.dao.matrixMap.MatrixMapService;
import com.dao.matrixMap.entity.Layout;
import com.dao.matrixMap.entity.SysCell;
import com.dao.matrixMap.entity.logic.LogicMap;
import com.dao.matrixMap.entity.logic.Station;
import com.dao.matrixMap.entity.logic.StationType;
import com.dao.memory.CommonSiteMemory;
import com.dao.memory.CommonSiteMemoryManager;
import com.dao.memory.GlobalMemory;
import com.dao.orderpool.TaskOrder;
import com.dao.orderpool.TaskOrderDTO;
import com.dao.orderpool.TaskOrderService;
import com.dao.resource.entity.AppointResource;
import com.dao.scene.custom.CustomTaskService;
import com.dao.scene.custom.dto.CustomTaskDTO;
import com.dao.scene.custom.entity.CustomAction;
import com.dao.scene.custom.entity.CustomStart;
import com.dao.scene.custom.entity.CustomTask;
import com.dao.scene.custom.entity.TargetAction;
import com.dao.scene.sorting.GoodsBindService;
import com.dao.scene.sorting.SorterGoodsRelation;
import com.dao.task.TaskService;
import com.dao.task.dto.VehicleTaskDTO;
import com.dao.task.entity.VehicleTask;
import com.dao.task.entity.VehicleTaskType;
import com.dao.template.service.FormTemplateService;
import com.dao.translate.I18nService;
import com.dao.util.*;
import com.dao.vehicle.dto.VehicleWorkStatusDTO;
import com.dao.vertx.STOMPoverWebsocket;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationContext;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Slf4j
@Service
public class StationService {

    private RMSLogService rmsLogService;

    @Autowired
    void initLog(RMSLogService rmsLogService) {
        rmsLogService.setLog(log);
        this.rmsLogService = rmsLogService;
    }

    @Autowired
    private StationProxyRepository stationProxyRepository;

    @Autowired
    private CommonSiteMemoryManager commonSiteMemoryManager;

    @LazyInjectOnce
    private MatrixMapService matrixMapService;

    @Autowired
    private CustomTaskService customTaskService;

    @Autowired
    private StationTaskRepository stationTaskRepository;

    @Autowired
    private StationTaskHistoryRepository stationTaskHistoryRepository;

    @Autowired
    private TaskService taskService;

    @Autowired
    private I18nService i18nService;

    @Autowired
    private LoadService loadService;

    @Autowired
    private FormTemplateService formTemplateService;

    @Autowired
    private GoodsBindService goodsBindService;

    @Autowired
    private STOMPoverWebsocket stomPoverWebsocket;

    @Autowired
    private ApplicationContext applicationContext;

    @Autowired
    private StationDetailRepository stationDetailRepository;

    @LazyInjectOnce
    private TaskOrderService taskOrderService;

    @Autowired
    private MongoTemplate mongoTemplate;

    @Autowired
    private StationProxyImp stationProxyImp;

    @Autowired
    protected RMSEventBus rmsEventBus;

    Map<String, Integer> loadTaskCountMap = new HashMap<>();

    /**
     * 根据载具站点build站点任务
     * @param siteId
     * @param stationTask
     * @return
     */
    public StationTask buildLoadStationTask(Integer siteId,StationTask stationTask){
        if(stationTask.getBuildFlag() != null && stationTask.getBuildFlag()){
            return stationTask;
        }
        Map<String,Object> params = stationTask.getParams();
        if(params == null){
            params = new HashMap<>();
        }
        if(stationTask.getSourceFromLoad() != null && stationTask.getSourceFromLoad() && stationTask.getLoadCode() != null){
            String loadId = Util.createId(siteId,stationTask.getLoadType(),stationTask.getLoadCode());
            StationProxy stationProxy = getStationProxiesByStationCode(siteId,stationTask.getStationCode());
            if(stationProxy != null){
                List<StationProxyTask> stationProxyTasks = stationProxy.getStationProxyTasks();
                if(!CollectionUtils.isEmpty(stationProxyTasks)){
                    for(StationProxyTask stationProxyTask : stationProxyTasks){
                        Map<String,Object> executeParams = stationProxyTask.getParams();
                        String customTaskCode = stationProxyTask.getCustomTaskCode();
                        CustomTask customTask = customTaskService.getCustomTaskByCustomCode(siteId,customTaskCode);
                        if(customTask == null){
                            customTask = GlobalMemory.customTaskMap.get(customTaskCode);
                        }
                        if(customTask != null){
                            for(CustomAction customAction : customTask.getCustomActions().values()){
                                ReplaceUtil.buildTaskLoadParams(customAction,stationTask.getLoadCode(),stationTask.getLoadType(),params,executeParams,siteId);
                                ReplaceUtil.buildLoadAngle(customAction,stationTask.getLoadAngle(),params);
                            }
                            if(!CollectionUtils.isEmpty(customTask.getCustomPreActions())){
                                for(CustomAction customAction : customTask.getCustomPreActions().values()){
                                    ReplaceUtil.buildTaskLoadParams(customAction,stationTask.getLoadCode(),stationTask.getLoadType(),params,executeParams,siteId);
                                    ReplaceUtil.buildLoadAngle(customAction,stationTask.getLoadAngle(),params);
                                }
                            }
                        }
                    }
                }
            }
        }else if(stationTask.getSourceType() != null){
            List<String> sourceCode = stationTask.getSourceCode();
            String sourceType = stationTask.getSourceType();

            StationProxy stationProxy = getStationProxiesByStationCode(siteId,stationTask.getStationCode());
            if(stationProxy != null){
                List<StationProxyTask> stationProxyTasks = stationProxy.getStationProxyTasks();
                if(!CollectionUtils.isEmpty(stationProxyTasks)){
                    boolean build = false;
                    for(StationProxyTask stationProxyTask : stationProxyTasks){
                        if(build){
                            break;
                        }
                        String customTaskCode = stationProxyTask.getCustomTaskCode();
                        CustomTask customTask = customTaskService.getCustomTaskByCustomCode(siteId,customTaskCode);
                        if(customTask == null){
                            customTask = GlobalMemory.customTaskMap.get(customTaskCode);
                        }
                        if(customTask != null){
                            if(!CollectionUtils.isEmpty(customTask.getCustomActions())){
                                for(int i = 0;i < customTask.getCodes().size();i++){
                                    String actionCode = customTask.getCodes().get(i);
                                    CustomAction customAction = customTask.getCustomActions().get(actionCode);
                                    if(customAction == null){
                                        continue;
                                    }
                                    build = ReplaceUtil.buildTaskResourceParams(customAction,sourceCode,sourceType,params,stationProxyTask.getParams(),siteId,build,true);
                                    ReplaceUtil.buildLoadAngle(customAction,stationTask.getLoadAngle(),params);
                                    if(build){
                                        break;
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        //build target
        buildStationTaskTarget(stationTask,siteId,params);
        stationTask.setParams(params);
        stationTask.setBuildFlag(true);
        return stationTask;
    }

    public boolean checkExpression(String stationType,String expression,Map<String,Object> params){
        StationProxyService stationProxyService = stationProxyService(stationType);
        return stationProxyService.checkExpression(expression,params);
    }

    public StationReport getRealTimeStationReport(Integer siteId, String stationCode){
        StationReport stationReport = new StationReport();
        stationReport.setStationCode(stationCode);
        Station station = MatrixMapUtil.getStationByStationCode(matrixMapService.getCachedActiveMapBySiteId(siteId),stationCode);
        if(station != null){
            StationProxyService stationProxyService = stationProxyService(station.getCustomType());
            return stationProxyService.getRealTimeStationReport(siteId,stationCode);
        }else{
            return stationReport;
        }
    }

    public Map<String,Object> buildStationTaskTarget(StationTask stationTask,Integer siteId,Map<String,Object> params){
        List<String> targetCode = stationTask.getTargetCode();
        String targetType = stationTask.getTargetType();
        if(targetType != null){
            StationProxy stationProxy = getStationProxiesByStationCode(siteId,stationTask.getStationCode());
            if(stationProxy != null){
                List<StationProxyTask> stationProxyTasks = stationProxy.getStationProxyTasks();
                if(!CollectionUtils.isEmpty(stationProxyTasks)){
                    boolean build = false;
                    for(int i = stationProxyTasks.size()-1;i >= 0;i--){
                        if(build){
                            break;
                        }
                        StationProxyTask stationProxyTask = stationProxyTasks.get(i);
                        String customTaskCode = stationProxyTask.getCustomTaskCode();
                        CustomTask customTask = customTaskService.getCustomTaskByCustomCode(siteId,customTaskCode);
                        if(customTask == null){
                            customTask = GlobalMemory.customTaskMap.get(customTaskCode);
                        }
                        if(customTask != null){
                            if(!CollectionUtils.isEmpty(customTask.getCustomActions())){
                                for(int j = customTask.getCodes().size()-1; j >= 0;j--){
                                    String actionCode = customTask.getCodes().get(j);
                                    CustomAction customAction = customTask.getCustomActions().get(actionCode);
                                    if(customAction == null){
                                        continue;
                                    }
                                    build = ReplaceUtil.buildTaskResourceParams(customAction,targetCode,targetType,params,stationProxyTask.getParams(),siteId,build,false);
                                    ReplaceUtil.buildLoadAngle(customAction,stationTask.getLoadAngle(),params);
                                    if(build){
                                        break;
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        return params;
    }

    public StationTask saveStationTask(StationTask stationTask){
        //stationTask.setId(Util.createId(stationTask.getSiteId(),stationTask.getStationCode(),System.currentTimeMillis()));
        stationTask.setStatus(TaskStatus.New);
        StationTask result = stationTaskRepository.save(stationTask);
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(stationTask.getSiteId());
        commonSiteMemory.addStationTask(result);
        return result;
    }

    public List<StationTask> getStationTaskPool(Integer siteId){
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        List<StationTask> stationTasks = new ArrayList<>();
        for(StationTask stationTask : commonSiteMemory.getStationTaskMap().values()){
            stationTask.setLoadTypeName(loadService.getLoadTypeNameTranslation(stationTask.getLoadType(),commonSiteMemory));
            stationTasks.add(stationTask);
        }
        return stationTasks;
    }

    public PageResponseData<StationTaskHistory> getStationTasks(StationSearchParam param){
        Query query = param.buildQuery();

        SpringDataPageable pageable = new SpringDataPageable();
        //开始页
        pageable.setPageNumber(param.getCurrent());
        if (!param.pageSizeCheck()) {
            throw new RMSException(ResultCode.FAILED.getCode(), MessageConstant.PLATFORM_WCSEXCEPTION_PAGE_PAGESIZEPARAMERROR);
        }
        //每页条数
        pageable.setPageSize(param.getSize());
        List<Sort.Order> orders = new ArrayList<>();
        orders.add(new Sort.Order(Sort.Direction.DESC, "updateTime"));
        Sort sort = Sort.by(orders);
        pageable.setSort(sort);

        //查询出一共的条数
        Long total = mongoTemplate.count(query, StationTaskHistory.class);
        int totalPage;
        if (total % param.getSize() == 0) {
            totalPage = total.intValue() / param.getSize();
        } else {
            totalPage = total.intValue() / param.getSize() + 1;
        }
//        query.fields().include("taskId").include("customTaskCode").include("customName").include("customCode").include("vehicleType")
//                .include("currentVehicleCode").include("taskStatus").include("targetCellId").include("loadType").include("loads")
//                .include("errorReason").include("createdByUser").include("createTime").include("updatedByUser").include("updateTime")
        //查询
        List<StationTaskHistory> list = mongoTemplate.find(query.with(pageable), StationTaskHistory.class);
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(param.getSiteId());
        for (StationTaskHistory stationTask : list){
            String loadType = stationTask.getLoadType();
            if (loadType != null){
                String typeName = loadService.getLoadTypeNameTranslation(loadType,commonSiteMemory);
                stationTask.setLoadTypeName(typeName);
            }
        }
        PageResponseData<StationTaskHistory> pageResponseData = new PageResponseData<>();
        pageResponseData.setContent(list, param.getCurrent(), param.getSize(), total.intValue(), totalPage);
        return pageResponseData;
    }

    public List<StationTask> getStationTasks(Integer siteId,TaskStatus taskStatus){
        return stationTaskRepository.findBySiteIdAndStatus(siteId,taskStatus);
    }

    public StationTask getStationTask(String id){
        return stationTaskRepository.findById(id).orElse(null);
    }

    public StationTask getStationTaskHistory(String id){
        return stationTaskHistoryRepository.findById(id).map(s->Util.GSON.fromJson(Util.GSON.toJson(s),StationTask.class)).orElse(null);
    }

    public void saveStationProxy(StationProxy stationProxy){
        String id = Util.createId(stationProxy.getSiteId(),stationProxy.getStationCode());
        stationProxy.setId(id);
        stationProxyRepository.save(stationProxy);
    }
    public void saveAllStationProxy(List<StationProxy> stationProxyList){
        if (CollectionUtils.isEmpty(stationProxyList)){
            return;
        }
        for (StationProxy stationProxy : stationProxyList){
            String id = Util.createId(stationProxy.getSiteId(),stationProxy.getStationCode());
            stationProxy.setId(id);
        }
        stationProxyRepository.saveAll(stationProxyList);
    }

    public List<StationProxy> getStationProxies(Integer siteId){
        return stationProxyRepository.findBySiteId(siteId);
    }

    public StationProxy getStationProxiesByStationCode(Integer siteId,String stationCode){
        if(StringUtils.isEmpty(stationCode) || siteId == null){
            return null;
        }
        String id = Util.createId(siteId,stationCode);
        StationProxy stationProxy = stationProxyRepository.findById(id).orElse(null);
        if(stationProxy == null){
            stationProxy = getNormalStationProxy(siteId,stationCode);
        }
        return stationProxy;
    }

    public StationProxy getNormalStationProxy(Integer siteId,String stationCode){
        try {
            Layout siteMap = matrixMapService.getCachedActiveMapBySiteId(siteId);
            Station station = MatrixMapUtil.getStationByStationCode(siteMap,stationCode);
            if(station != null){
                StationProxyService stationProxyService = stationProxyService(station.getCustomType());
                if(stationProxyService != null){
                    return stationProxyService.getStationProxyByStation(siteId,station);
                }
            }
        }catch(Exception e){
            rmsLogService.error(siteId, "查询站点详情出错[{}]",Util.GSON.toJson(e));
            return null;
        }
        return null;
    }

    /**
     * 取消站点任务
     * @param stationTaskIds
     * @param siteId
     */
    public void cancelStationTask(List<String> stationTaskIds,Integer siteId){
        if(siteId != null && !CollectionUtils.isEmpty(stationTaskIds)){
            CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
            for(String stationTaskId : stationTaskIds){
                StationTask stationTask = commonSiteMemory.getStationTaskMap().get(stationTaskId);
                if(stationTask == null){
                    stationTask = getStationTask(stationTaskId);
                }
                if(stationTask == null){
                    continue;
                }
                if(TaskStatus.Finished.equals(stationTask.getStatus()) || TaskStatus.Cancelled.equals(stationTask.getStatus())){
                    continue;
                }
                commonSiteMemory.cancelStationTask(stationTaskId);
            }
        }
    }

    /**
     * 站点代理
     * @param siteId
     */
    public void stationProxy(Integer siteId){
        if (commonSiteMemoryManager.isSystemLock()){
            Layout layout = matrixMapService.getCachedActiveMapBySiteId(siteId);
            if(layout == null){
                return;
            }
            Map<String,Station> stationMap = new HashMap<>();
            List<String> stationTypes = new ArrayList<>();
            Map<String,LogicMap> logicMapList = layout.getAreaList();
            List<Station> stationList;
            if (!CollectionUtils.isEmpty(logicMapList)) {
                for (LogicMap logicMap : logicMapList.values()) {
                    stationList = logicMap.getStationList();
                    if (CollectionUtils.isEmpty(stationList)) {
                        continue;
                    }
                    for (Station station : stationList) {
                        stationMap.putIfAbsent(station.getCode(), station);
                        if(!stationTypes.contains(station.getCustomType())){
                            stationTypes.add(station.getCustomType());
                        }
                    }
                }
            }
            if(!CollectionUtils.isEmpty(stationMap)){
                CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
                if(!CollectionUtils.isEmpty(commonSiteMemory.getStationTaskMap())){
                    List<StationTask> stationTasks = new ArrayList<>(commonSiteMemory.getStationTaskMap().values());
                    Map<String,List<StationTask>> stationTaskMap = stationTasks.stream().collect(Collectors.toMap(StationTask::getStationCode, Lists::newArrayList, (List<StationTask> newValueList, List<StationTask> oldValueList) ->
                    {
                        oldValueList.addAll(newValueList);
                        return oldValueList;
                    }));
                    if(!CollectionUtils.isEmpty(stationTaskMap)){
                        Iterator<String> stationCodeIterator = stationTaskMap.keySet().iterator();
                        List<StationProxy> stationProxies = stationProxyRepository.findBySiteId(siteId);
                        Map<String,StationProxy> stationProxyMap = stationProxies.stream().collect(Collectors.toMap(StationProxy::getStationCode, Function.identity(),(k1,k2)->k1));
                        while (stationCodeIterator.hasNext()){
                            String stationCode = stationCodeIterator.next();
                            List<StationTask> tasks = stationTaskMap.get(stationCode);
                            Station station = stationMap.get(stationCode);
                            StationProxy stationProxy = stationProxyMap.get(stationCode);
                            if(stationProxy == null){
                                stationProxy = getNormalStationProxy(siteId,stationCode);
                            }
                            if(stationProxy == null){
                                rmsLogService.debug(siteId,"当前站点[{}]无模版，无法下发站点任务!",stationCode);
                            }
                            if(!CollectionUtils.isEmpty(tasks)){
                                executeStationTask(siteId,commonSiteMemory,station,stationProxy,tasks);
                            }
                        }
                    }
                }
                for(String stationType : stationTypes){
                    if(!StationType.COMMON.toString().equals(stationType)){
                        StationProxyService stationProxyService = stationProxyService(stationType);
                        if(stationProxyService != null){
                            stationProxyService.callAndReleaseStation(siteId);
                        }
                    }
                }
            }
        }

    }

    public void executeStationTask(Integer siteId,CommonSiteMemory commonSiteMemory,Station station,StationProxy stationProxy,List<StationTask> stationTasks){
        try {
            StationProxyService stationProxyService = stationProxyService(station.getCustomType());
            stationProxyService.executeStationTask(siteId,commonSiteMemory,station,stationProxy,stationTasks);
        }catch (Exception e){
            rmsLogService.error(null,"当前没有该站点类型[{}]的代理",station.getCustomType());
        }
    }





    public List<StationProxyExpression> getStationProxyExpression(){
        List<StationProxyExpression> stationProxyExpressions = new ArrayList<>();
        Map<String,Object> params = new HashMap<>();
        params.put("locationIdHasLoad",null);
        StationProxyExpression locationHasLoad = new StationProxyExpression();
        locationHasLoad.setExpression("locationHasLoad");
        locationHasLoad.setParams(params);
        locationHasLoad.setName(i18nService.getValueFromI18n(locationHasLoad.getExpression()));
        stationProxyExpressions.add(locationHasLoad);

        Map<String,Object> appointLoadParams = new HashMap<>();
        appointLoadParams.put("location",null);
        StationProxyExpression locationHasAppointLoad = new StationProxyExpression();
        locationHasAppointLoad.setExpression("locationHasAppointLoad");
        locationHasAppointLoad.setParams(appointLoadParams);
        locationHasAppointLoad.setName(i18nService.getValueFromI18n(locationHasAppointLoad.getExpression()));
        stationProxyExpressions.add(locationHasAppointLoad);

        Map<String,Object> hasFullLoadParam = new HashMap<>();
        hasFullLoadParam.put("locationIdHasFullLoad",null);
        StationProxyExpression locationHasFullLoad = new StationProxyExpression();
        locationHasFullLoad.setExpression("locationHasFullLoad");
        locationHasFullLoad.setParams(hasFullLoadParam);
        locationHasFullLoad.setName(i18nService.getValueFromI18n(locationHasFullLoad.getExpression()));
        stationProxyExpressions.add(locationHasFullLoad);

        Map<String,Object> hasEmptyLoadParam = new HashMap<>();
        hasEmptyLoadParam.put("locationIdHasEmptyLoad",null);
        StationProxyExpression locationHasEmptyLoad = new StationProxyExpression();
        locationHasEmptyLoad.setExpression("locationHasEmptyLoad");
        locationHasEmptyLoad.setParams(hasEmptyLoadParam);
        locationHasEmptyLoad.setName(i18nService.getValueFromI18n(locationHasEmptyLoad.getExpression()));
        stationProxyExpressions.add(locationHasEmptyLoad);

        Map<String,Object> locationParams = new HashMap<>();
        locationParams.put("locationIdNoLoad",null);
        StationProxyExpression locationNoLoad = new StationProxyExpression();
        locationNoLoad.setExpression("locationNoLoad");
        locationNoLoad.setParams(locationParams);
        locationNoLoad.setName(i18nService.getValueFromI18n(locationNoLoad.getExpression()));
        stationProxyExpressions.add(locationNoLoad);

        Map<String,Object> allLocationHasLoadParam = new HashMap<>();
        allLocationHasLoadParam.put("allLocationIdHasLoad",null);
        StationProxyExpression allLocationHasLoad = new StationProxyExpression();
        allLocationHasLoad.setExpression("allLocationHasLoad");
        allLocationHasLoad.setParams(allLocationHasLoadParam);
        allLocationHasLoad.setName(i18nService.getValueFromI18n(allLocationHasLoad.getExpression()));
        stationProxyExpressions.add(allLocationHasLoad);

        Map<String,Object> allLocationNoLoadParam = new HashMap<>();
        allLocationNoLoadParam.put("allLocationIdNoLoad",null);
        StationProxyExpression allLocationNoLoad = new StationProxyExpression();
        allLocationNoLoad.setExpression("allLocationNoLoad");
        allLocationNoLoad.setParams(allLocationNoLoadParam);
        allLocationNoLoad.setName(i18nService.getValueFromI18n(allLocationNoLoad.getExpression()));
        stationProxyExpressions.add(allLocationNoLoad);

        StationProxyExpression isOrderAndSortExecute = new StationProxyExpression();
        isOrderAndSortExecute.setExpression("isOrderAndSortExecute");
        isOrderAndSortExecute.setParams(new HashMap<>());
        isOrderAndSortExecute.setName(i18nService.getValueFromI18n(isOrderAndSortExecute.getExpression()));
        stationProxyExpressions.add(isOrderAndSortExecute);

        return stationProxyExpressions;
    }

    public StationDetailDTO getStationDetail(Integer siteId,String stationCode){

            if(stationCode == null){
                return null;
            }
            Layout layout = matrixMapService.getCachedActiveMapBySiteId(siteId);
            Station station = MatrixMapUtil.getStationByStationCode(layout,stationCode);

            if(station != null){
                String id = Util.createId(siteId,layout.getId(),station.getCode());
                StationDetail stationDetail = stationDetailRepository.findById(id).orElse(null);
                StationDetailDTO stationDetailDTO = new StationDetailDTO();
                stationDetailDTO.setStation(station);
                stationDetailDTO.setStationCode(stationCode);
                StationProxy stationProxy = getStationProxiesByStationCode(siteId,stationCode);
                stationDetailDTO.setStationProxy(stationProxy);
                if (null != stationDetail) {
                    stationDetailDTO.setUpdatedByUser(stationDetail.getUpdatedByUser());
                    stationDetailDTO.setAdditionalInfo(stationDetail.getAdditionalInfo());
                    stationDetailDTO.setStatus(stationDetail.getStatus());
                }else{
                    stationDetailDTO.setStatus(Status.STOP);
                }
                try {
                    StationProxyService stationProxyService = stationProxyService(station.getCustomType());
                    Object stationCallDTO = stationProxyService.getAutoTaskConfigByStationCode(siteId,stationCode);
                    stationDetailDTO.setStationCallDTO(stationCallDTO);
                    Integer stationTask = stationProxyService.getStationTask(siteId, stationCode);
                    stationDetailDTO.setStationTask(stationTask);
                    Map<String,StationTypeDTO> stationTypeDTOMap = stationProxyService.getStationParams();
                    if(stationTypeDTOMap != null){
                        StationTypeDTO stationTypeDTO = stationTypeDTOMap.get(station.getCustomType());
                        if(stationTypeDTO != null){
                            stationDetailDTO.setSupportStatus(stationTypeDTO.isSupportStatus());
                        }
                    }
                }catch(Exception exception){
                    rmsLogService.debug(siteId, "查询站点详情出错[{}]",Util.GSON.toJson(exception));
                }
                return stationDetailDTO;
            }
        return null;
    }

    public StationProxyService stationProxyService(String stationType){
        StationProxyService stationProxyService = null;
        try {
            stationProxyService = SpringUtil.getBean(Constant.STATION_PROXY+stationType,StationProxyService.class);
        }catch(Exception exception){
            rmsLogService.error(null, "查询站点详情出错[{}]",Util.GSON.toJson(exception));
        }
        if(stationProxyService == null){
            stationProxyService = stationProxyImp;
        }
        return stationProxyService;
    }

    private void cancelNextTask(){

    }

    public List<StationTask> getStationTasksByOrderId(Integer siteId, String orderId){
        return stationTaskRepository.findBySiteIdAndOrderId(siteId,orderId);
    }

    /**
     * 获取所有站点列表
     * @param siteId
     * @return
     */
    public List<Station> getStationList(Integer siteId) {
        Layout layout = matrixMapService.getCachedActiveMapBySiteId(siteId);
        return MatrixMapUtil.getAllStation(layout);
    }

    /**
     * 根据站点code获取站点
     * @param siteId
     * @param stationCode
     * @return
     */
    public Station getStationByCode(Integer siteId, String stationCode) {
        Layout layout = matrixMapService.getCachedActiveMapBySiteId(siteId);
        return MatrixMapUtil.getStationByStationCode(layout,stationCode);
    }

    /**
     * 获取站点的所有任务
     * @param siteId
     * @param stationCode
     * @return
     */
    public List<VehicleTask> getTaskFormStationCode(Integer siteId, String stationCode) {
        if(StringUtils.isEmpty(siteId)){
            return new ArrayList<>();
        }
        //rmsLogService.debug(siteId, "站点[{}]的总任务数量[{}]",stationCode,stationTaskList.size());
        return getStationTasks(siteId).get(stationCode);
    }

    /**
     * 获取站点站点任务
     * @param siteId
     * @return
     */
    public Map<String,List<VehicleTask>> getStationTasks(Integer siteId) {
        if(StringUtils.isEmpty(siteId)){
            return new HashMap<>();
        }
        Map<String,List<VehicleTask>> stationTaskList = new HashMap<>();
        CommonSiteMemory siteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        List<VehicleTask> executeTasks = siteMemory.getAllExecuteTaskList();
        if (!CollectionUtils.isEmpty(executeTasks)){
            for (VehicleTask vehicleTask : executeTasks){
                Map<String, Object> actualTarget = vehicleTask.getActualTarget();
                if(actualTarget != null){
                    try {
                        for(Map.Entry<String,Object> entry : actualTarget.entrySet()){
                            String key = entry.getKey();
                            if(key != null && key.contains("sys_target_resource_type_code")){
                                Object targetType = entry.getValue();
                                if (ResourceType.STATION.toString().equals(String.valueOf(targetType))){
                                    String stepIndex = key.split("-")[1];
                                    Object targetId = actualTarget.get("sys_target_resource_id" + "-" + stepIndex);
                                    if(targetId != null){
                                        String stationCode = String.valueOf(targetId);
                                        List<VehicleTask> tasks =  stationTaskList.get(stationCode);
                                        if(tasks == null){
                                            tasks = new ArrayList<>();
                                        }
                                        tasks.add(vehicleTask);
                                        stationTaskList.put(stationCode,tasks);
                                    }
                                }
                            }
                        }
                    }catch (Exception e){
                        rmsLogService.error(siteId,"获取站点任务异常:{}",Util.getExceptionInfo(e));
                    }
                }
            }
        }
        //rmsLogService.trace(siteId, "站点[{}]的执行中的任务数量[{}]",stationCode,stationTaskList.size());
        Map<String, VehicleTask> pipelineTaskMap = siteMemory.getPipelineTaskMap();
        if (!CollectionUtils.isEmpty(pipelineTaskMap)){
            Collection<VehicleTask> piplineTasks = pipelineTaskMap.values();
            for(VehicleTask vehicleTask : piplineTasks){
                try {
                    CustomTask vehicleCustomTask = siteMemory.getCustomTaskMap().get(vehicleTask.getCustomCode());
                    if (vehicleCustomTask == null){
                        return stationTaskList;
                    }
                    Map<String, CustomAction> customActions = vehicleCustomTask.getCustomActions();
                    Collection<CustomAction> actions = customActions.values();
                    if (!CollectionUtils.isEmpty(actions)){
                        for (CustomAction customAction : actions){
                            TargetAction targetAction = customAction.getTargetAction();
                            if(targetAction == null){
                                continue;
                            }
                            Map<String, AppointResource> target = targetAction.getTarget();
                            if(!CollectionUtils.isEmpty(target)){
                                AppointResource targetResource = target.get("TARGET");
                                if (ResourceType.STATION.toString().equals(targetResource.getType())){
                                    List<String> codeList = targetResource.getCode();
                                    if (!CollectionUtils.isEmpty(codeList) && codeList.size() == 1){
                                        String targetCode = codeList.get(0);
                                        if(targetCode.contains("@")){ //变量
                                            String param = targetCode.substring(1);
                                            CustomTaskDTO customTaskDTO = vehicleTask.getCustomTaskDTO();
                                            Map<String, Object> params = customTaskDTO.getParams();
                                            Object value = params.get(param);
                                            if(value != null){
                                                String stationCode = String.valueOf(value);
                                                List<VehicleTask> tasks =  stationTaskList.get(stationCode);
                                                if(tasks == null){
                                                    tasks = new ArrayList<>();
                                                }
                                                tasks.add(vehicleTask);
                                                stationTaskList.put(stationCode,tasks);
                                            }
                                        }else {
                                            List<VehicleTask> tasks =  stationTaskList.get(targetCode);
                                            if(tasks == null){
                                                tasks = new ArrayList<>();
                                            }
                                            tasks.add(vehicleTask);
                                            stationTaskList.put(targetCode,tasks);
                                        }
                                    }
                                }
                            }
                        }
                    }
                }catch (Exception e){
                    rmsLogService.error(siteId,"获取站点任务异常:{}",Util.getExceptionInfo(e));
                }
            }
        }
        //rmsLogService.debug(siteId, "站点[{}]的总任务数量[{}]",stationCode,stationTaskList.size());
        return stationTaskList;
    }

    /**
     * 改变站点状态
     * @param siteId
     * @param stationStatus
     */
    public void changeStationStatus(Integer siteId, Map<String, Status> stationStatus) {
        if (CollectionUtils.isEmpty(stationStatus)){
            return;
        }
        Layout layout = matrixMapService.getCachedActiveMapBySiteId(siteId);
        Map<String,LogicMap> logicMapList = layout.getAreaList();
        if (!CollectionUtils.isEmpty(logicMapList)) {
            for (LogicMap logicMap : logicMapList.values()) {
                List<Station> stationList = logicMap.getStationList();
                if (!CollectionUtils.isEmpty(stationList)) {
                    for(Station station : stationList){
                        if(stationStatus.containsKey(station.getCode())){
                            Status status = stationStatus.get(station.getCode());
                            String id = Util.createId(siteId,layout.getId(),station.getCode());
                            StationDetail stationDetail = stationDetailRepository.findById(id).orElse(null);
                            if(stationDetail == null){
                                stationDetail = new StationDetail();
                                stationDetail.setId(id);
                                stationDetail.setSiteId(siteId);
                                stationDetail.setMapId(layout.getId());
                                stationDetail.setStationCode(station.getCode());
                            }
                            stationDetail.setStatus(status);
                            station.setStationStatus(status);
                            stationDetail.setUpdatedByUser(UserThreadLocalManager.getUserName());
                            stationDetail.setUpdateTime(LocalDateTime.now());
                            stationDetailRepository.save(stationDetail);
                            if(Status.START.equals(status)){ //站点开始，呼叫车到站点
                                //station.setStationStatus(Status.START);
                            } else if (Status.PAUSE.equals(status)) { //站点暂停，不继续呼叫车
                                //station.setStationStatus(Status.PAUSE);
                            } else if (Status.STOP.equals(status)) {
                                //station.setStationStatus(Status.STOP);
                                CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
                                Map<String, TaskOrder> taskOrderMap = commonSiteMemory.getTaskOrderMap();
                                TaskOrderDTO taskOrderDTO = new TaskOrderDTO();
                                taskOrderDTO.setTaskOrderIds(new ArrayList<>(taskOrderMap.keySet()));
                                taskOrderDTO.setSiteId(siteId);
                                taskOrderService.cancelTaskOrder(taskOrderDTO);
                                Map<String, TaskOrder> executeTaskOrderMap = commonSiteMemory.getExecuteTaskOrderMap();
                                //取消订单的任务都是new的
                                for (TaskOrder taskOrder : executeTaskOrderMap.values()){
                                    List<String> taskIds = taskOrder.getTaskIds();
                                    if (!CollectionUtils.isEmpty(taskIds)){
                                        Boolean isNew = true;
                                        for (String taskId : taskIds){
                                            StationTask stationTask = commonSiteMemory.getStationTaskMap().get(taskId);
                                            if (stationTask != null){
                                                if (TaskStatus.New.equals(stationTask.getStatus())){
                                                    isNew = true;
                                                }else if (TaskStatus.Executing.equals(stationTask.getStatus())){
                                                    Map<String, String> taskIdList = stationTask.getTaskIds();
                                                    if (!CollectionUtils.isEmpty(taskIdList)){
                                                        for (String task : taskIdList.values()){
                                                            VehicleTask taskFromExecute = commonSiteMemory.getTaskFromExecute(task);
                                                            if (taskFromExecute != null){
                                                                isNew = false;
                                                                break;
                                                            }
                                                        }
                                                    }
                                                    if (!isNew){
                                                        break;
                                                    }
                                                }
                                            }else {
                                                VehicleTask taskFromExecute = commonSiteMemory.getTaskFromExecute(taskId);
                                                if (taskFromExecute != null){
                                                    isNew = false;
                                                    break;
                                                }
                                            }
                                        }
                                        if (isNew){
                                            //取消订单
                                            TaskOrderDTO OrderDTO = new TaskOrderDTO();
                                            OrderDTO.setTaskOrderIds(Arrays.asList(taskOrder.getId()));
                                            OrderDTO.setSiteId(siteId);
                                            taskOrderService.cancelTaskOrder(OrderDTO);
                                        }
                                    }else {
                                        TaskOrderDTO order = new TaskOrderDTO();
                                        order.setTaskOrderIds(Arrays.asList(taskOrder.getId()));
                                        order.setSiteId(siteId);
                                        taskOrderService.cancelTaskOrder(order);
                                    }
                                }
                                if (StationType.PICK.toString().equals(station.getCustomType()) || StationType.SORTER.toString().equals(station.getCustomType())){//取消掉分拣工作站的新建任务
                                    List<VehicleTask> stationTaskList = new ArrayList<>();
                                    Map<String, VehicleTask> pipelineTaskMap = commonSiteMemory.getPipelineTaskMap();
                                    Map<String, VehicleTask> executeTaskMap = commonSiteMemory.getExecuteTaskMap();
                                    List<VehicleTask> vehicleTaskList = new ArrayList<>();
                                    if (!CollectionUtils.isEmpty(pipelineTaskMap)){
                                        vehicleTaskList.addAll(pipelineTaskMap.values());
                                    }
                                    if (!CollectionUtils.isEmpty(executeTaskMap)){
                                        vehicleTaskList.addAll(executeTaskMap.values());
                                    }
                                    for(VehicleTask vehicleTask : vehicleTaskList){
                                        String customTaskCode = vehicleTask.getOrderId();
                                        VehicleInfo vehicleInfo = commonSiteMemory.getVehicleInfoByVehicleCode(vehicleTask.getCurrentVehicleCode(), vehicleTask.getVehicleModel());
                                        if (vehicleInfo != null){
                                            List<Container> containers = vehicleInfo.getContainers();
                                            List<Container> fullContainers = containers.stream().filter(container -> container.getLoadUniqueId() != null).collect(Collectors.toList());
                                            if (!CollectionUtils.isEmpty(fullContainers)){
                                                continue;
                                            }
                                        }
                                        CustomTask vehicleCustomTask = customTaskService.getCustomTaskByCustomCode(siteId,customTaskCode);
                                        if (vehicleCustomTask == null){
                                            continue;
                                        }
                                        Map<String, CustomAction> customActions = vehicleCustomTask.getCustomActions();
                                        Collection<CustomAction> actions = customActions.values();
                                        if (!CollectionUtils.isEmpty(actions)){
                                            for (CustomAction customAction : actions){
                                                TargetAction targetAction = customAction.getTargetAction();
                                                if(targetAction == null){
                                                    continue;
                                                }
                                                Map<String, AppointResource> target = targetAction.getTarget();
                                                if(!CollectionUtils.isEmpty(target)){
                                                    AppointResource targetResource = target.get("TARGET");
                                                    if (ResourceType.STATION.toString().equals(targetResource.getType())){
                                                        List<String> codeList = targetResource.getCode();
                                                        if (!CollectionUtils.isEmpty(codeList)){
                                                            String targetCode = codeList.get(0);
                                                            if(targetCode.contains("@")){ //变量
                                                                String param = targetCode.substring(1);
                                                                CustomTaskDTO customTaskDTO = vehicleTask.getCustomTaskDTO();
                                                                Map<String, Object> params = customTaskDTO.getParams();
                                                                Object value = params.get(param);
                                                                if (String.valueOf(value).contains(station.getCode())){
                                                                    stationTaskList.add(vehicleTask);
                                                                }
                                                            }
//                                                    else {
//                                                        if (stationCode.equals(targetCode)){
//                                                            stationTaskList.add(vehicleTask);
//                                                        }
//                                                    }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                    VehicleTaskDTO vehicleTaskDTO = new VehicleTaskDTO();
                                    List<String> idList = stationTaskList.stream().map(VehicleTask::getTaskId).collect(Collectors.toList());
                                    vehicleTaskDTO.setTaskIdList(idList);
                                    vehicleTaskDTO.setSiteId(siteId);
                                    vehicleTaskDTO.setIsForce(true);
                                    taskService.cancelTask(vehicleTaskDTO);
                                }
                            }
                            //推送前端站点状态
                            PushStationDTO pushStationDTO = new PushStationDTO();
                            pushStationDTO.setStationCode(station.getCode());
                            pushStationDTO.setStatus(status);
                            pushStationDTO.setId(station.getId());
                            pushStationDTO.setAngle(station.getAngle());
                            pushStationDTO.setStopLocationId(station.getStopLocationId());
                            pushStationDTO.setMaxVehicle(station.getMaxVehicle());
                            try {
                                StationProxyService stationProxyService = stationProxyService(station.getCustomType());
                                pushStationDTO.setTaskQuantity(stationProxyService.getStationTask(siteId,station.getCode()));
                            }catch (Exception e){
                                rmsLogService.error(siteId,"获取站点[{}]在途任务数量异常:{}",station.getCode(),Util.getExceptionInfo(e));
                            }
                            String stationJson = Util.GSON.toJson(pushStationDTO);
                            stomPoverWebsocket.sendToTopic("ui_monitor_station." + Util.getMonitorPrefix(siteId), stationJson);
                            rmsEventBus.pubEvent(siteId, WebHookTopic.PLATFORM_STATION_STATUS_CHANGE.toString(),new WebHookMessage(pushStationDTO),null,null,null,null);
                        }
                    }
                }

            }
        }
    }


    /**
     * 改变站点状态
     * @param siteId
     * @param stationDetailDTOs
     */
    public void changeStationDetail(Integer siteId, Map<String,StationDetailDTO> stationDetailDTOs) {
        if (CollectionUtils.isEmpty(stationDetailDTOs)){
            return;
        }
        Layout layout = matrixMapService.getCachedActiveMapBySiteId(siteId);
        Map<String,LogicMap> logicMapList = layout.getAreaList();
        if (!CollectionUtils.isEmpty(logicMapList)){
            for(LogicMap logicMap : logicMapList.values()){
                List<Station> stationList = logicMap.getStationList();
                if (!CollectionUtils.isEmpty(stationList)) {
                    for(Station station : stationList){
                        if(stationDetailDTOs.containsKey(station.getCode())){
                            String stationCode = station.getCode();
                            StationDetailDTO stationDetailDTO = stationDetailDTOs.get(stationCode);
                            Status status = stationDetailDTO.getStatus();
                            if (StringUtils.isEmpty(stationCode) || null == status) {
                                continue;
                            }
                            String id = Util.createId(siteId,layout.getId(),station.getCode());
                            StationDetail stationDetail = stationDetailRepository.findById(id).orElse(null);
                            if(stationDetail == null){
                                stationDetail = new StationDetail();
                                stationDetail.setId(id);
                                stationDetail.setSiteId(siteId);
                                stationDetail.setMapId(layout.getId());
                                stationDetail.setStationCode(station.getCode());
                            }
                            stationDetail.setStatus(status);
                            station.setStationStatus(status);
                            stationDetail.setUpdatedByUser(UserThreadLocalManager.getUserName());
                            stationDetail.setUpdateTime(LocalDateTime.now());
                            stationDetail.setAdditionalInfo(stationDetailDTO.getAdditionalInfo());
                            stationDetailRepository.save(stationDetail);
                            StationProxyService stationProxyService = stationProxyService(station.getCustomType());
                            stationProxyService.changeStationDetail(stationDetail);
                            if(Status.START.equals(status)){ //站点开始，呼叫车到站点
                                //station.setStationStatus(Status.START);
                            } else if (Status.PAUSE.equals(status)) { //站点暂停，不继续呼叫车
                                //station.setStationStatus(Status.PAUSE);
                            } else if (Status.STOP.equals(status)) {
                                //station.setStationStatus(Status.STOP);
                                CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
                                Map<String, TaskOrder> taskOrderMap = commonSiteMemory.getTaskOrderMap();
                                TaskOrderDTO taskOrderDTO = new TaskOrderDTO();
                                taskOrderDTO.setTaskOrderIds(new ArrayList<>(taskOrderMap.keySet()));
                                taskOrderDTO.setSiteId(siteId);
                                taskOrderService.cancelTaskOrder(taskOrderDTO);
                                Map<String, TaskOrder> executeTaskOrderMap = commonSiteMemory.getExecuteTaskOrderMap();
                                //取消订单的任务都是new的
                                for (TaskOrder taskOrder : executeTaskOrderMap.values()){
                                    List<String> taskIds = taskOrder.getTaskIds();
                                    if (!CollectionUtils.isEmpty(taskIds)){
                                        Boolean isNew = true;
                                        for (String taskId : taskIds){
                                            StationTask stationTask = commonSiteMemory.getStationTaskMap().get(taskId);
                                            if (stationTask != null){
                                                if (TaskStatus.New.equals(stationTask.getStatus())){
                                                    isNew = true;
                                                }else if (TaskStatus.Executing.equals(stationTask.getStatus())){
                                                    Map<String, String> taskIdList = stationTask.getTaskIds();
                                                    if (!CollectionUtils.isEmpty(taskIdList)){
                                                        for (String task : taskIdList.values()){
                                                            VehicleTask taskFromExecute = commonSiteMemory.getTaskFromExecute(task);
                                                            if (taskFromExecute != null){
                                                                isNew = false;
                                                                break;
                                                            }
                                                        }
                                                    }
                                                    if (!isNew){
                                                        break;
                                                    }
                                                }
                                            }else {
                                                VehicleTask taskFromExecute = commonSiteMemory.getTaskFromExecute(taskId);
                                                if (taskFromExecute != null){
                                                    isNew = false;
                                                    break;
                                                }
                                            }
                                        }
                                        if (isNew){
                                            //取消订单
                                            TaskOrderDTO OrderDTO = new TaskOrderDTO();
                                            OrderDTO.setTaskOrderIds(Arrays.asList(taskOrder.getId()));
                                            OrderDTO.setSiteId(siteId);
                                            taskOrderService.cancelTaskOrder(OrderDTO);
                                        }
                                    }else {
                                        TaskOrderDTO order = new TaskOrderDTO();
                                        order.setTaskOrderIds(Arrays.asList(taskOrder.getId()));
                                        order.setSiteId(siteId);
                                        taskOrderService.cancelTaskOrder(order);
                                    }
                                }
                                if (StationType.PICK.toString().equals(station.getCustomType()) || StationType.SORTER.toString().equals(station.getCustomType())){//取消掉分拣工作站的新建任务
                                    List<VehicleTask> stationTaskList = new ArrayList<>();
                                    Map<String, VehicleTask> pipelineTaskMap = commonSiteMemory.getPipelineTaskMap();
                                    Map<String, VehicleTask> executeTaskMap = commonSiteMemory.getExecuteTaskMap();
                                    List<VehicleTask> vehicleTaskList = new ArrayList<>();
                                    if (!CollectionUtils.isEmpty(pipelineTaskMap)){
                                        vehicleTaskList.addAll(pipelineTaskMap.values());
                                    }
                                    if (!CollectionUtils.isEmpty(executeTaskMap)){
                                        vehicleTaskList.addAll(executeTaskMap.values());
                                    }
                                    for(VehicleTask vehicleTask : vehicleTaskList){
                                        String customTaskCode = vehicleTask.getOrderId();
                                        VehicleInfo vehicleInfo = commonSiteMemory.getVehicleInfoByVehicleCode(vehicleTask.getCurrentVehicleCode(), vehicleTask.getVehicleModel());
                                        if (vehicleInfo != null){
                                            List<Container> containers = vehicleInfo.getContainers();
                                            List<Container> fullContainers = containers.stream().filter(container -> container.getLoadUniqueId() != null).collect(Collectors.toList());
                                            if (!CollectionUtils.isEmpty(fullContainers)){
                                                continue;
                                            }
                                        }
                                        CustomTask vehicleCustomTask = customTaskService.getCustomTaskByCustomCode(siteId,customTaskCode);
                                        if (vehicleCustomTask == null){
                                            continue;
                                        }
                                        Map<String, CustomAction> customActions = vehicleCustomTask.getCustomActions();
                                        Collection<CustomAction> actions = customActions.values();
                                        if (!CollectionUtils.isEmpty(actions)){
                                            for (CustomAction customAction : actions){
                                                TargetAction targetAction = customAction.getTargetAction();
                                                if(targetAction == null){
                                                    continue;
                                                }
                                                Map<String, AppointResource> target = targetAction.getTarget();
                                                if(!CollectionUtils.isEmpty(target)){
                                                    AppointResource targetResource = target.get("TARGET");
                                                    if (ResourceType.STATION.toString().equals(targetResource.getType())){
                                                        List<String> codeList = targetResource.getCode();
                                                        if (!CollectionUtils.isEmpty(codeList)){
                                                            String targetCode = codeList.get(0);
                                                            if(targetCode.contains("@")){ //变量
                                                                String param = targetCode.substring(1);
                                                                CustomTaskDTO customTaskDTO = vehicleTask.getCustomTaskDTO();
                                                                Map<String, Object> params = customTaskDTO.getParams();
                                                                Object value = params.get(param);
                                                                if (String.valueOf(value).contains(stationCode)){
                                                                    stationTaskList.add(vehicleTask);
                                                                }
                                                            }
//                                                    else {
//                                                        if (stationCode.equals(targetCode)){
//                                                            stationTaskList.add(vehicleTask);
//                                                        }
//                                                    }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                    VehicleTaskDTO vehicleTaskDTO = new VehicleTaskDTO();
                                    List<String> idList = stationTaskList.stream().map(VehicleTask::getTaskId).collect(Collectors.toList());
                                    vehicleTaskDTO.setTaskIdList(idList);
                                    vehicleTaskDTO.setSiteId(siteId);
                                    vehicleTaskDTO.setIsForce(true);
                                    taskService.cancelTask(vehicleTaskDTO);
                                }
                            }
                            //推送前端站点状态
                            PushStationDTO pushStationDTO = new PushStationDTO();
                            pushStationDTO.setStationCode(stationCode);
                            pushStationDTO.setStatus(status);
                            pushStationDTO.setId(station.getId());
                            pushStationDTO.setAngle(station.getAngle());
                            pushStationDTO.setStopLocationId(station.getStopLocationId());
                            pushStationDTO.setMaxVehicle(station.getMaxVehicle());
                            try {
                                pushStationDTO.setTaskQuantity(stationProxyService.getStationTask(siteId,stationCode));
                            }catch (Exception e){
                                rmsLogService.error(siteId,"获取站点[{}]在途任务数量异常:{}",stationCode,Util.getExceptionInfo(e));
                            }

                            String stationJson = Util.GSON.toJson(pushStationDTO);
                            stomPoverWebsocket.sendToTopic("ui_monitor_station." + Util.getMonitorPrefix(siteId), stationJson);
                            rmsEventBus.pubEvent(siteId, WebHookTopic.PLATFORM_STATION_STATUS_CHANGE.toString(),new WebHookMessage(pushStationDTO),null,null,null,null);
                        }
                    }
                }
            }
        }
    }

    /**
     * pda站点呼叫任务线程
     * @param siteId
     */
    public void stationTask(Integer siteId){
        if (commonSiteMemoryManager.isSystemLock()){
            CommonSiteMemory siteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
            try {
                List<Station> stationList = this.getStationList(siteId);
                Map<String,List<VehicleTask>> stationTasks = getStationTasks(siteId);
                for (Station station : stationList){
                    String stationCode = station.getCode();
                    Integer maxVehicle = station.getMaxVehicle();
                    if (maxVehicle == null){
                        maxVehicle = 10;
                    }
                    if (Status.START.equals(station.getStationStatus()) && StationType.WORK.toString().equals(station.getCustomType())){ //站点开始，呼叫小车到已经开始的站点去
                        List<VehicleTask> taskFormStationCode = stationTasks.get(stationCode);
                        //判断在途任务数量有没有达到最大值
                        if (taskFormStationCode != null && taskFormStationCode.size() < maxVehicle){
                            Map<String, VehicleWorkStatusDTO> vehicleWorkStatusMap = siteMemory.getVehicleWorkStatusMap();
                            List<VehicleWorkStatusDTO> idleSorterVehicles = vehicleWorkStatusMap.values().stream().
                                    filter(vehicleWorkStatusDTO -> siteId.equals(vehicleWorkStatusDTO.getSiteId()) && vehicleWorkStatusDTO.getVehicleType()
                                            .contains("sorter") && VehicleStatus.Idle.equals(vehicleWorkStatusDTO.getVehicleStatus())).collect(Collectors.toList());
                            CustomTaskDTO customTaskDTO = new CustomTaskDTO();
                            customTaskDTO.setTriggerId(stationCode);
                            customTaskDTO.setSiteId(siteId);
                            //Map<String,Object> params = new HashMap<>();
                            //rmsLogService.trace(siteId,"pda站点模拟空闲的分拣车[{}]",Util.GSON.toJson(idleSorterVehicles));
                            if (!CollectionUtils.isEmpty(idleSorterVehicles)){
                                StationProxy stationProxy = this.getStationProxiesByStationCode(siteId, stationCode);
                                if (stationProxy != null && StationProxyType.Custom.equals(stationProxy.getStationProxyType())){
                                    List<StationProxyTask> stationProxyTasks = stationProxy.getStationProxyTasks();
                                    StationProxyTask stationProxyTask = stationProxyTasks.get(0);
                                    String customTaskCode = stationProxyTask.getCustomTaskCode();
                                    customTaskDTO.setCode(customTaskCode);
                                    VehicleWorkStatusDTO vehicleWorkStatusDTO = idleSorterVehicles.get(0);
                                    //params.put("run_target",stationCode);
                                    Map<String, Object> params = stationProxyTask.getParams();
                                    for (String variable : params.keySet()){
                                        params.put(variable, stationProxy.getStationCode());
                                    }
                                    customTaskDTO.setParams(params);
                                    customTaskDTO.setCreateCode(UserThreadLocalManager.getUserName());
                                    VehicleTask vehicleTask = customTaskService.runCustomTask(customTaskDTO);
                                    rmsLogService.debug(siteId,"pda站点模拟呼叫一辆小车[{}],任务id[{}]",vehicleWorkStatusDTO.getVehicleCode(),vehicleTask.getTaskId());
                                }
                            }
                        }
                        //设置站点有多少在途车数
                        if(taskFormStationCode != null){
                            station.setTaskNumber(taskFormStationCode.size());
                        }
                    }else if (Status.STOP.equals(station.getStationStatus()) && StationType.WORK.toString().equals(station.getCustomType())){ //站点状态结束，等待任务取消掉，站点的车呼叫回休息区
                        Collection<VehicleTask> pipeLineTask = siteMemory.getPipelineTaskMap().values();
                        List<VehicleTask> sorterPiplineTasks = pipeLineTask.stream().filter(vehicleTask -> vehicleTask.getVehicleType() != null && vehicleTask.getVehicleType().contains("sorter")).collect(Collectors.toList());
                        List<String> taskIds = new ArrayList<>();
                        if (!CollectionUtils.isEmpty(sorterPiplineTasks)){
                            for (VehicleTask vehicleTask : sorterPiplineTasks){
                                CustomTaskDTO customTaskDTO = vehicleTask.getCustomTaskDTO();
                                String triggerId = customTaskDTO.getTriggerId();
                                if (!StringUtils.isEmpty(triggerId) && triggerId.equals(stationCode)){
                                    taskIds.add(vehicleTask.getTaskId());
                                    VehicleTaskDTO vehicleTaskDTO = new VehicleTaskDTO();
                                    vehicleTaskDTO.setTaskIdList(taskIds);
                                    vehicleTaskDTO.setSiteId(siteId);
                                    vehicleTaskDTO.setIsForce(true);
                                    taskService.cancelTask(vehicleTaskDTO);
                                }
                            }
                        }
                        //正在执行到站点的任务
                        Collection<VehicleTask> executeTasks = siteMemory.getExecuteTaskMap().values();
                        List<VehicleTask> sorterTasks = executeTasks.stream().filter(vehicleTask -> vehicleTask.getVehicleType().contains("sorter")).collect(Collectors.toList());
                        Map<String, String> vehicleCodeTypeMap = sorterTasks.stream().collect(Collectors.toMap(VehicleTask::getCurrentVehicleCode, VehicleTask::getVehicleType));
                        if (!CollectionUtils.isEmpty(sorterTasks)){
                            Map<String, String> cancelTaskVehicle = new HashMap<>();
                            for (VehicleTask vehicleTask : sorterTasks){
                                if(VehicleTaskType.RUN_TO_REST.toString().equals(vehicleTask.getVehicleTaskType())){
                                    continue;
                                }
                                List<String> executeTaskIds = new ArrayList<>();
                                CustomTaskDTO customTaskDTO = vehicleTask.getCustomTaskDTO();
                                if (customTaskDTO.getTriggerId() != null && customTaskDTO.getTriggerId().equals(stationCode)){
                                    executeTaskIds.add(vehicleTask.getTaskId());
                                    VehicleTaskDTO vehicleTaskDTO = new VehicleTaskDTO();
                                    vehicleTaskDTO.setTaskIdList(executeTaskIds);
                                    vehicleTaskDTO.setSiteId(siteId);
                                    vehicleTaskDTO.setIsForce(true);
                                    taskService.cancelTask(vehicleTaskDTO);
                                    cancelTaskVehicle.put(vehicleTask.getCurrentVehicleCode(),vehicleTask.getVehicleType());
                                }
                            }
                            //Thread.sleep(1000); //任务取消有一小段时间小车connecting，发不了任务
                            //取消的执行的任务发送小车回休息区
                            if(!CollectionUtils.isEmpty(cancelTaskVehicle)){
                                for(String vehicleCode : cancelTaskVehicle.keySet()){
                                    CustomTaskDTO taskDTO = new CustomTaskDTO();
                                    taskDTO.setSiteId(siteId);
                                    taskDTO.setTriggerId(stationCode);
                                    taskDTO.setCode(VehicleTaskType.RUN_TO_REST.toString());
                                    Map<String,Object> params = new HashMap<>();
                                    params.put("vehicleType",vehicleCodeTypeMap.get(vehicleCode));
                                    params.put("vehicle",vehicleCode);
                                    taskDTO.setParams(params);
                                    customTaskService.runCustomTask(taskDTO);
                                }
                            }
                        }
                    }
                }
            }catch(Exception exception){
                rmsLogService.error(siteId,"pda站点呼叫任务异常[{}]",Util.getExceptionInfo(exception));
            }
        }
    }


    /**
     * 释放车回休息区
     * @param siteId
     * @param vehicleCode
     * @param vehicleModel
     * @return
     */
    public VehicleTask releaseVehicleToRest(Integer siteId, String vehicleCode, String vehicleModel) {
        CustomTaskDTO customTaskDTO = new CustomTaskDTO();
        customTaskDTO.setSiteId(siteId);
        customTaskDTO.setCreateCode(UserThreadLocalManager.getUserName());
        customTaskDTO.setCode(VehicleTaskType.RUN_TO_REST.toString());
        Map<String,Object> params = new HashMap<>();
        params.put("vehicleModel", vehicleModel);
        params.put("vehicle",vehicleCode);
        customTaskDTO.setParams(params);
        VehicleTask vehicleTask = customTaskService.runCustomTask(customTaskDTO);
        return vehicleTask;
    }

    /**
     * 根据locationID查找车辆
     * @param siteId
     * @param locationId
     * @return
     */
    public VehicleInfo getVehicleInfoByLocationId(Integer siteId, String locationId) {
        CommonSiteMemory siteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        Map<String, VehicleInfo> vehicleInfoBySite = siteMemory.getVehicleInfoMap();
        List<VehicleInfo> vehicleInfoList = vehicleInfoBySite.values().stream().filter(vehicleInfo -> locationId.equals(vehicleInfo.getCurrentLocationId())).collect(Collectors.toList());
        VehicleInfo vehicleInfo = null;
        if (!CollectionUtils.isEmpty(vehicleInfoList)){
            vehicleInfo = vehicleInfoList.get(0);
        }
        if (vehicleInfo != null){
            VehicleWorkStatusDTO vehicleWorkStatus = siteMemory.getVehicleWorkStatus(vehicleInfo.getVehicleCode(), vehicleInfo.getVehicleModel());
            VehicleTask vehicleTask = siteMemory.getTaskFromExecuteByVehicleCode(vehicleInfo.getVehicleCode(), vehicleInfo.getVehicleModel());
            if (vehicleTask != null && !VehicleStatus.StandBy.equals(vehicleWorkStatus.getVehicleStatus())){
                return null;
            }
        }
        return vehicleInfo;
    }

    /**
     * 分拣抛货
     * @param siteId
     * @param pdaStationTaskDTO
     */
    public VehicleTask deliverTask(Integer siteId,PdaStationTaskDTO pdaStationTaskDTO) {
        if (pdaStationTaskDTO == null || pdaStationTaskDTO.getStationCode() == null){
            rmsLogService.debug(siteId,"分拣车任务释放的站点code为空");
            return null;
        }
        Layout layout = matrixMapService.getCachedActiveMapBySiteId(siteId);
        StationProxy stationProxy = this.getStationProxiesByStationCode(siteId, pdaStationTaskDTO.getStationCode());
        if (stationProxy != null){
            List<StationProxyTask> stationProxyTasks = stationProxy.getStationProxyTasks();
            if (!CollectionUtils.isEmpty(stationProxyTasks) && stationProxyTasks.size()>=2){
                StationProxyTask stationProxyTask = stationProxyTasks.get(1);
                String customTaskCode = stationProxyTask.getCustomTaskCode();
                Map<String, Object> params = stationProxyTask.getParams();
                CustomTask customTask = GlobalMemory.customTaskMap.get(customTaskCode);
                if(customTask == null){
                    return null;
                }
                CustomStart customStart = customTask.getCustomStart();
                AppointResource startResource = customStart.getVehicle();
                String type = startResource.getType();
                if (!ResourceType.VEHICLE.toString().equals(type) || !"sorter".equals(startResource.getParamType())){
                    return null;
                }
//            List<String> value = startResource.getCode();
//            if(CollectionUtils.isEmpty(value)){ //没有值返回
//                return;
//            }
//            String vehicleVariable = value.get(0);
//            if (vehicleVariable.contains("@")){
//                if (CollectionUtils.isEmpty(params)){
//                    params = new HashMap<>();
//                }
//                String param = vehicleVariable.split("@")[1];
//                params.put(param,pdaStationTaskDTO.getVehicleCode());
//            }
                CustomTaskDTO customTaskDTO = new CustomTaskDTO();
                customTaskDTO.setSiteId(siteId);
                customTaskDTO.setCreateCode(UserThreadLocalManager.getUserName());
                customTaskDTO.setCode(customTaskCode);
                VehicleContainerDTO vehicleContainerDTO = new VehicleContainerDTO();
                String vehicleCode = pdaStationTaskDTO.getVehicleCode();
                String vehicleModel = pdaStationTaskDTO.getVehicleModel();
                if (vehicleModel == null){
                    vehicleModel = "sorter";
                }
                CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
                VehicleModel model = commonSiteMemory.getVehicleModel(vehicleModel);
                //如果没有传小车id，根据stationCode查站点前的小车
                VehicleInfo vehicleInfo = null;
                if(!StringUtils.isEmpty(vehicleCode)){
                    if(vehicleModel != null){
                        String id = Util.createId(siteId,vehicleModel,vehicleCode);
                        vehicleInfo = commonSiteMemory.getVehicleInfoMap().get(id);
                    }else{
                        List<VehicleInfo> vehicleInfos = commonSiteMemory.getVehicleInfoMap().values().stream()
                                .filter(vehicle -> vehicleCode.equals(vehicle.getVehicleCode())).collect(Collectors.toList());
                        if(!CollectionUtils.isEmpty(vehicleInfos)){
                            vehicleInfo = vehicleInfos.get(0);
                        }
                    }
                }else {
                    Station currentStation = this.getStationByCode(siteId, pdaStationTaskDTO.getStationCode());
                    String stopLocationId = currentStation.getStopLocationId(); //取出的locationId，转成cellId
                    SysCell sysCell = layout.getSysCellMap().get(stopLocationId);
                    if (sysCell != null && sysCell.getCellMap() != null){
                        String finalVehicleModel = vehicleModel;
                        List<VehicleInfo> vehicleInfos = commonSiteMemory.getVehicleInfoMap().values().stream()
                                .filter(vehicle -> stopLocationId.equals(vehicle.getCurrentLocationId()) && (finalVehicleModel == null || finalVehicleModel.equals(vehicle.getVehicleModel()))).collect(Collectors.toList());
                        if (!CollectionUtils.isEmpty(vehicleInfos)){
                            vehicleInfo = vehicleInfos.get(0);
                            rmsLogService.debug(siteId,"站点前的小车编码[{}]",vehicleInfo.getVehicleCode());
                        }
                    }
                }
                if (vehicleInfo != null){
                    List<String> value = startResource.getCode();
                    if(CollectionUtils.isEmpty(value)){ //任务准备阶段没有选择车类型，返回
                        rmsLogService.debug(siteId, "抛货任务没有配置小车变量");
                        return null;
                    }
                    String vehicleVariable = value.get(0);
                    if (vehicleVariable.contains("@")){
                        if (CollectionUtils.isEmpty(params)){
                            params = new HashMap<>();
                        }
                        String param = vehicleVariable.split("@")[1];
                        params.put(param,vehicleInfo.getVehicleCode());
                    }

                    vehicleContainerDTO.setVehicleCode(vehicleInfo.getVehicleCode());
                    vehicleContainerDTO.setVehicleModel(vehicleModel);
                    vehicleContainerDTO.setSiteId(siteId);
                    String frontRollerTarget = pdaStationTaskDTO.getFrontRollerTarget();
                    String backRollerTarget = pdaStationTaskDTO.getBackRollerTarget();
                    String frontAndBackRollerTarget = pdaStationTaskDTO.getFrontAndBackRollerTarget();
                    List<Container> containers = vehicleInfo.getContainers();
                    for (Container container : containers){
                        if(container != null){
                            container.setLoadCode(null);
                            container.setLoadUniqueId(null);
                        }
                    }
                    List<ContainerDTO> containerList = new ArrayList<>();
                    List<GoodsTargetDTO> sorterGoodsParamDTOList = pdaStationTaskDTO.getGoodsTargets();
                    Container frontRoller = containers.stream().filter(container -> container.getIndex() == 0).findFirst().orElse(null);
                    Container backRoller = containers.stream().filter(container -> container.getIndex() == 1).findFirst().orElse(null);
                    Container twinRoller = containers.stream().filter(container -> container.getIndex() == 2).findFirst().orElse(null);
                    Map<String, CustomAction> customPreActions = customTask.getCustomPreActions();
                    Collection<CustomAction> preActions = customPreActions.values(); //取前置任务的抛货动作
                    if (!CollectionUtils.isEmpty(preActions)){
                        for(CustomAction customAction : preActions){
                            TargetAction targetAction = customAction.getTargetAction();
                            if(targetAction == null){
                                continue;
                            }
                            List<VehicleAction> lastActions = targetAction.getLastActions();
                            if(!CollectionUtils.isEmpty(lastActions)){
                                VehicleAction putAction = lastActions.stream().filter(vehicleAction -> "P2".equals(vehicleAction.getActionId())).findFirst().orElse(null);
                                List<ActionParameter> actionParameters = putAction.getActionParameters();
                                ActionParameter rollerParam = actionParameters.stream().filter(actionParameter -> "ROLLER".equals(actionParameter.getKey())).findFirst().orElse(null);
                                if (rollerParam != null){
                                    if("1".equals(rollerParam.getValue())){ //前滚筒 设置车载容器
                                        if (twinRoller != null && twinRoller.getLoadUniqueId()!=null && twinRoller.getLoadCode()!=null){ //双滚筒上有货物，不继续放了
                                            rmsLogService.debug(siteId, "滚筒上已经有一个大件货物");
                                            continue;
                                        }
                                        if (StringUtils.isEmpty(frontRollerTarget)){ //传的参数为空，跳过设置车载容器
                                            continue;
                                        }

                                        String deliveryPort = null;
                                        if (!CollectionUtils.isEmpty(sorterGoodsParamDTOList)){ //寻找包裹和投递口绑定关系
                                            GoodsTargetDTO frontRollerGoods = sorterGoodsParamDTOList.stream().filter(sorterGoodsParamDTO -> frontRollerTarget != null && frontRollerTarget.equals(sorterGoodsParamDTO.getGoodsCode())).findFirst().orElse(null);
                                            if (frontRollerGoods!= null){
                                                deliveryPort = frontRollerGoods.getDeliveryPort(); //投递口
                                            }
                                        }
                                        if(deliveryPort == null){ //没有传给我们投递口，从关系绑定表查找
                                            SorterGoodsRelation goodsRelation = goodsBindService.getSorterGoodsRelationByGoodsCode(frontRollerTarget, siteId);
                                            if (goodsRelation != null){
                                                deliveryPort = goodsRelation.getDeliveryPort();
                                            }
                                        }
                                        if (deliveryPort != null){
                                            AppointResource target = targetAction.getTarget().get("TARGET");
                                            if (target != null){
                                                String targetStation = target.getCode().get(0).split("@")[1];
                                                params.put(targetStation,deliveryPort);
                                            }
                                            ContainerDTO frontContainer = new ContainerDTO();
                                            frontContainer.setIndex(0);
                                            frontContainer.setLoadCode(frontRollerTarget);
                                            frontContainer.setLoadUniqueId("#virtual" + frontRollerTarget);//加#virtual判断货物是否在我们系统
                                            containerList.add(frontContainer);
                                        }
                                    }

                                    if("2".equals(rollerParam.getValue())){ //后滚筒 设置车载容器
                                        if (twinRoller != null && twinRoller.getLoadUniqueId()!=null && twinRoller.getLoadCode()!=null){ //双滚筒上有货物，不继续放了
                                            rmsLogService.debug(siteId, "滚筒上已经有一个大件货物");
                                            continue;
                                        }
                                        if (StringUtils.isEmpty(backRollerTarget)){ //传的参数为空，跳过设置车载容器
                                            continue;
                                        }

                                        String deliveryPort = null;
                                        if (!CollectionUtils.isEmpty(sorterGoodsParamDTOList)){ //寻找包裹和投递口绑定关系
                                            GoodsTargetDTO frontRollerGoods = sorterGoodsParamDTOList.stream().filter(sorterGoodsParamDTO -> backRollerTarget != null && backRollerTarget.equals(sorterGoodsParamDTO.getGoodsCode())).findFirst().orElse(null);
                                            if (frontRollerGoods!= null){
                                                deliveryPort = frontRollerGoods.getDeliveryPort(); //投递口
                                            }
                                        }
                                        if(deliveryPort == null){ //没有传给我们投递口，从关系绑定表查找
                                            SorterGoodsRelation goodsRelation = goodsBindService.getSorterGoodsRelationByGoodsCode(backRollerTarget, siteId);
                                            if(goodsRelation != null){
                                                deliveryPort = goodsRelation.getDeliveryPort();
                                            }
                                        }
                                        if (deliveryPort != null){
                                            AppointResource target = targetAction.getTarget().get("TARGET");
                                            if (target != null){
                                                String targetStation = target.getCode().get(0).split("@")[1];
                                                params.put(targetStation,deliveryPort);
                                            }
                                            ContainerDTO backContainer = new ContainerDTO();
                                            backContainer.setIndex(1);
                                            backContainer.setLoadCode(backRollerTarget);
                                            backContainer.setLoadUniqueId("#virtual" + backRollerTarget);//加#virtual判断货物是否在我们系统
                                            containerList.add(backContainer);
                                        }
                                    }

                                    if("3".equals(rollerParam.getValue())){ //前后滚筒 设置车载容器
                                        if((frontRoller != null && frontRoller.getLoadUniqueId() != null && frontRoller.getLoadCode() != null )
                                                && (backRoller != null  && backRoller.getLoadUniqueId() != null && backRoller.getLoadCode() != null)){ //前后滚筒都不空
                                            rmsLogService.debug(siteId, "前后两个滚筒都有货物");
                                            continue;
                                        }
                                        if (StringUtils.isEmpty(frontAndBackRollerTarget)){ //传的参数为空，跳过设置车载容器
                                            continue;
                                        }

                                        String deliveryPort = null;
                                        if (!CollectionUtils.isEmpty(sorterGoodsParamDTOList)){ //寻找包裹和投递口绑定关系
                                            GoodsTargetDTO frontRollerGoods = sorterGoodsParamDTOList.stream().filter(sorterGoodsParamDTO -> frontAndBackRollerTarget != null && frontAndBackRollerTarget.equals(sorterGoodsParamDTO.getGoodsCode())).findFirst().orElse(null);
                                            if (frontRollerGoods!= null){
                                                deliveryPort = frontRollerGoods.getDeliveryPort(); //投递口
                                            }
                                        }
                                        if(deliveryPort == null){ //没有传给我们投递口，从关系绑定表查找
                                            SorterGoodsRelation goodsRelation = goodsBindService.getSorterGoodsRelationByGoodsCode(frontAndBackRollerTarget, siteId);
                                            if (goodsRelation != null){
                                                deliveryPort = goodsRelation.getDeliveryPort();
                                            }
                                        }
                                        if (deliveryPort != null){
                                            AppointResource target = targetAction.getTarget().get("TARGET");
                                            if (target != null){
                                                String targetStation = target.getCode().get(0).split("@")[1];
                                                params.put(targetStation,deliveryPort);
                                            }
                                            ContainerDTO frontAndBackContainer = new ContainerDTO();
                                            frontAndBackContainer.setIndex(2);
                                            frontAndBackContainer.setLoadCode(frontAndBackRollerTarget);
                                            frontAndBackContainer.setLoadUniqueId("#virtual" + frontAndBackRollerTarget); //加#virtual判断货物是否在我们系统
                                            containerList.add(frontAndBackContainer);
                                        }
                                    }
                                }
                                vehicleContainerDTO.setContainerDTOS(containerList);
                                loadService.setVehicleContainers(vehicleContainerDTO);
                            }

                        }

                    }
                    //替换接任务点变量
                    //拿站点里配置的接任务点
                    Map<String, CustomAction> customActions = customTask.getCustomActions();
                    Collection<CustomAction> actions = customActions.values();
                    //地图里的接任务点
                    String areaCode = vehicleInfo.getAreaCode();
                    List<String> taskCellLocations = MatrixMapUtil.getTaskeCellIdsByLogicId(areaCode,layout,model.getSupportMapIds());
                    //转成locationId
                    if (!CollectionUtils.isEmpty(actions)){
                        for (CustomAction customAction : actions){
                            TargetAction targetAction = customAction.getTargetAction();
                            if(targetAction == null){
                                continue;
                            }
                            AppointResource target = targetAction.getTarget().get("TARGET");
                            if (ParamType.TASK_CELL.toString().equals(target.getType())){
                                String targetStation = target.getCode().get(0).split("@")[1];
                                Station station = this.getStationByCode(siteId, pdaStationTaskDTO.getStationCode());
                                //地图里有接任务点也加进去
                                if (CollectionUtils.isEmpty(taskCellLocations)){
                                    taskCellLocations = Arrays.asList(station.getOutStationLocation());
                                }else {
                                    taskCellLocations.add(station.getOutStationLocation());
                                }
                                params.put(targetStation,taskCellLocations);
                            }
                        }
                    }
                    params.put("appoint_vehicle", true);
                    customTaskDTO.setParams(params);
                    VehicleTask vehicleTask = customTaskService.runCustomTask(customTaskDTO);
                    return vehicleTask;
                }
//            MatrixMap matrixMap = matrixMapService.getActiveMapBySite(siteId);
//            List<LogicMap> logicAreaList = matrixMap.getLogicAreaList();
//            LogicMap logicMap = logicAreaList.get(0);
//            Map<String, Scope> routeMap = logicMap.getRouteMap();
//            Scope scope = routeMap.get("DEFAULT");
//            List<Integer> waitCellIds = scope.getWaitCellIds();
//            if (!CollectionUtils.isEmpty(waitCellIds)){
//                Integer waitCellId = waitCellIds.get(0);
//                Map<String, Cell> cellMap = matrixMap.getCellMap();
//                Cell cell = cellMap.get(String.valueOf(waitCellId));
//                params.put("wait_cell",cell.getLocationId());
//            }
            }
        }
        return null;
    }

    /**
     * 获取站点相关的站点信息和小车信息
     * @param siteId
     * @param stationCode
     * @return
     */
    public PDAStationDTO getPDAStationByStationCode(Integer siteId, String stationCode) {
        StationDetailDTO stationDetail = this.getStationDetail(siteId, stationCode);
        PDAStationDTO pdaStationDTO = new PDAStationDTO();
        if (stationDetail != null && stationDetail.getStation()!=null){
            Station station = stationDetail.getStation();
            pdaStationDTO.setStationStatus(station.getStationStatus());
            pdaStationDTO.setId(station.getId());
            pdaStationDTO.setCode(station.getCode());
            pdaStationDTO.setName(station.getName());
            String stationLocationId = station.getStopLocationId();
            pdaStationDTO.setStopLocationId(stationLocationId);
            pdaStationDTO.setMaxTaskNum(station.getMaxVehicle());
            VehicleInfo vehicleInfo = this.getVehicleInfoByLocationId(siteId, stationLocationId);
            if (vehicleInfo != null){
                pdaStationDTO.setVehicleCode(vehicleInfo.getVehicleCode());
                pdaStationDTO.setVehicleType(vehicleInfo.getVehicleType());
                pdaStationDTO.setVehicleModel(vehicleInfo.getVehicleModel());
            }
            List<VehicleTask> taskList = this.getTaskFormStationCode(siteId, stationCode);
            pdaStationDTO.setStationTasks(taskList.size());
        }
        return pdaStationDTO;
    }



    /**
     * 是否可以入站
     * @param siteId
     * @param vehicleAction
     * @return
     */
    public boolean canArriveStation(Integer siteId,VehicleAction vehicleAction){
        boolean canArrive = true;
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        String stationCode = null;
        String taskId = null;
        String vehicleId = null;
        if (vehicleAction != null){
            stationCode = vehicleAction.getActionParameters().get(1).getValue();
            taskId = vehicleAction.getActionParameters().get(2).getValue();
            if(!StringUtils.isEmpty(stationCode)){
                VehicleTask vehicleTask = commonSiteMemory.getTaskFromExecute(taskId);
                vehicleId = Util.createId(siteId,vehicleTask.getVehicleModel(),vehicleTask.getCurrentVehicleCode());
                String customTaskCode = vehicleTask.getOrderId();
                if(customTaskCode != null){
                    TaskOrder taskOrder = commonSiteMemory.getExecuteTaskOrder(customTaskCode);
                    StationTask stationTask = commonSiteMemory.getStationTaskMap().get(customTaskCode);
                    if(taskOrder == null){
                        if(stationTask != null){
                            taskOrder = commonSiteMemory.getExecuteTaskOrder(stationTask.getOrderId());
                        }
                    }
                    if(taskOrder != null && taskOrder.getBatchNumber() != null && taskOrder.getArrivalSequence() != null){
                        List<TaskOrder> taskOrders = commonSiteMemory.getExecuteTaskOrderByArrivalSequenceAndSort(taskOrder.getOrderCode(),taskOrder.getBatchNumber(),taskOrder.getArrivalSequence());
                        if(!CollectionUtils.isEmpty(taskOrders)){

                            //看下第一个订单的任务里面有没有自己，没有就说明还没轮到自己做
                            for(int i = 0;i < taskOrders.size();i++){
                                TaskOrder order = taskOrders.get(i);
                                if(!ParamType.STATION.toString().equals(order.getTargetType())){
                                    continue;
                                }
                                if(!stationCode.equals(order.getTarget())){
                                    continue;
                                }
                                List<String> taskIds = order.getTaskIds();
                                if(CollectionUtils.isEmpty(taskIds)){
                                    canArrive = false;
                                    break;
                                }

                                if(taskIds.contains(taskId) || (stationTask != null && taskIds.contains(stationTask.getId()))){
                                    break;
                                }
                                LockStationValue lockStationValue = commonSiteMemory.getStationLockMap().get(stationCode);
                                if(lockStationValue == null){
                                    canArrive = false;
                                    break;
                                }
                                if(lockStationValue.getTaskOrderIds().contains(order.getId())){
                                    //当前订单还在站点
                                    //看下是否有到点信息
                                    boolean flag = false;
                                    for(String orderTaskId : taskIds){

                                        StationTask orderStationTask = commonSiteMemory.getStationTaskMap().get(orderTaskId);
                                        if(orderStationTask == null){
                                            orderStationTask = getStationTask(orderTaskId);
                                        }
                                        if(orderStationTask == null){
                                            VehicleTask orderVehicleTask = commonSiteMemory.getTaskFromExecute(orderTaskId);
                                            if(orderVehicleTask == null){
                                                orderVehicleTask = taskService.getTaskHistoryById(orderTaskId);
                                            }
                                            if(orderVehicleTask != null && lockStationValue.getArriveStationVehicles().contains(Util.createId(orderVehicleTask.getSiteId(),orderVehicleTask.getVehicleModel(),orderVehicleTask.getCurrentVehicleCode()))){
                                                flag = true;
                                                break;
                                            }
                                        }else if(!CollectionUtils.isEmpty(orderStationTask.getTaskIds())){
                                            Map<String,String> stationTasks = orderStationTask.getTaskIds();
                                            if(!CollectionUtils.isEmpty(stationTasks)){
                                                for(String id : stationTasks.values()){
                                                    VehicleTask orderVehicleTask = commonSiteMemory.getTaskFromExecute(id);
                                                    if(orderVehicleTask != null && lockStationValue.getArriveStationVehicles().contains(Util.createId(orderVehicleTask.getSiteId(),orderVehicleTask.getVehicleModel(),orderVehicleTask.getCurrentVehicleCode()))){
                                                        flag = true;
                                                        break;
                                                    }
                                                }
                                                if(flag){
                                                    break;
                                                }
                                            }
                                        }
                                    }
                                    if(!flag){
                                        canArrive = false;
                                        break;
                                    }
                                }

                            }
                        }
                    }
                }
            }
        }
        if(canArrive){
            //锁入站
            if(stationCode != null && vehicleId != null){
                commonSiteMemory.lockStationArrive(stationCode,vehicleId);
                rmsLogService.trace(siteId, "小车[{}]进站[{}]!", vehicleId, stationCode);
            }
        }
        return canArrive;
    }

    /**
     * 入站
     * @param siteId
     * @param vehicleAction
     * @return
     */
    public void arriveStation(Integer siteId,VehicleAction vehicleAction){
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        if (vehicleAction != null) {
            String stationCode = vehicleAction.getActionParameters().get(1).getValue();
            String taskId = vehicleAction.getActionParameters().get(2).getValue();
            if(!StringUtils.isEmpty(stationCode)){
                LockStationValue lockStationValue = commonSiteMemory.getStationLockMap().get(stationCode);
                if (null == lockStationValue) {
                    return;
                }
                VehicleTask vehicleTask = commonSiteMemory.getTaskFromExecute(taskId);
                String vehicleId = Util.createId(siteId,vehicleTask.getVehicleModel(),vehicleTask.getCurrentVehicleCode());
                rmsLogService.trace(siteId,"任务[{}]进站,当前站点信息[{}]",taskId,Util.GSON.toJson(lockStationValue));
                if(!lockStationValue.getArriveStationVehicles().contains(vehicleId)){
                    commonSiteMemory.lockStationArrive(stationCode,vehicleId);
                    String customTaskCode = vehicleTask.getOrderId();
                    if(customTaskCode != null){
                        TaskOrder taskOrder = commonSiteMemory.getExecuteTaskOrder(customTaskCode);
                        StationTask stationTask = commonSiteMemory.getStationTaskMap().get(customTaskCode);
                        if(stationTask != null){
                            stationTask.setArriveStation(0);
                            stationTask.setArriveTaskId(taskId);
                            stationTaskRepository.save(stationTask);
                            if(taskOrder == null){
                                taskOrder = commonSiteMemory.getExecuteTaskOrder(stationTask.getOrderId());
                            }
                        }
                        if(taskOrder != null){
                            //解除排队
                            if(stationTask != null){
                                commonSiteMemory.unlockStationWait(stationTask.getWaitCell(),stationTask.getId());
                            }
                            commonSiteMemory.unlockStationWaitOrder(stationCode,taskOrder.getId());
                        }
                    }
                }
            }
        }
    }

    /**
     * 出站
     * @param siteId
     * @param vehicleAction
     */
    public void outStation(Integer siteId,VehicleAction vehicleAction){
        if (vehicleAction != null){
            CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
            String stationCode = vehicleAction.getActionParameters().get(1).getValue();
            String taskId = vehicleAction.getActionParameters().get(2).getValue();
            if(!StringUtils.isEmpty(stationCode)){
                LockStationValue lockStationValue = commonSiteMemory.getStationLockMap().get(stationCode);
                if (null == lockStationValue) {
                    return;
                }
                VehicleTask vehicleTask = commonSiteMemory.getTaskFromExecute(taskId);
                String vehicleId = vehicleAction.getVehicleUniqueId();
                if(lockStationValue.getArriveStationVehicles().contains(vehicleId)){
                    rmsLogService.trace(siteId,"任务[{}]出站,当前站点信息[{}]",taskId,Util.GSON.toJson(lockStationValue));
                    commonSiteMemory.unlockStationArrive(stationCode,vehicleId);
                    if(vehicleTask != null){
                        String customTaskCode = vehicleTask.getOrderId();
                        if(customTaskCode != null){
                            TaskOrder taskOrder = commonSiteMemory.getExecuteTaskOrder(customTaskCode);
                            StationTask stationTask = commonSiteMemory.getStationTaskMap().get(customTaskCode);
                            if(stationTask != null){
                                stationTask.setArriveStation(1);
                                stationTaskRepository.save(stationTask);
                                if(taskOrder == null){
                                    taskOrder = commonSiteMemory.getExecuteTaskOrder(stationTask.getOrderId());
                                }
                            }
                            if(taskOrder != null){
                                commonSiteMemory.unlockStation(stationCode,taskOrder.getId());
                            }
                        }
                    }
                }
            }
        }
    }

    /**
     * 分拣车发送任务到移动框内
     * @param siteId
     * @param sorterGoodsPutDTO
     */
    public void sorterPutMoveBox(Integer siteId, SorterGoodsPutDTO sorterGoodsPutDTO) {
        Integer putLocationId = sorterGoodsPutDTO.getPutLocationId();
        if (siteId == null || putLocationId == null){
            rmsLogService.debug(siteId, "发送分拣抛货任务失败，site[{}]或抛货的点位[{}]为空",siteId, putLocationId);
            return;
        }
        CommonSiteMemory siteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        String stationCode = sorterGoodsPutDTO.getStationCode();
        //判断这个站点有任务跳过

        Map<String, Load> loadMap = siteMemory.getLoadMap();
        List<Load> loadList = loadMap.values().stream().filter(load -> putLocationId.toString().equals(load.getLocationId())).collect(Collectors.toList());
        if (!CollectionUtils.isEmpty(loadList)){
            Load load = loadList.get(0);
            if (!CollectionUtils.isEmpty(loadTaskCountMap)){
//                String vehicleType = sorterGoodsPutDTO.getVehicleType();
//                if (vehicleType == null){
//                    vehicleType = "sorter";
//                }
//                String finalVehicleType = vehicleType;
//                Station currentStation = this.getStationByCode(siteId, sorterGoodsPutDTO.getStationCode());
//                String stopLocationId = currentStation.getStopLocationId(); //取出的locationId，转成cellId
//                MatrixMap activeMap = matrixMapService.getActiveMapBySite(siteId);
//                List<Cell> cellList = activeMap.getCellMap().values().stream().filter(cell -> stopLocationId.equals(cell.getLocationId())).collect(Collectors.toList());
//                VehicleInfo vehicleInfo = null;
//                if (!CollectionUtils.isEmpty(cellList)){
//                    Cell cell = cellList.get(0);
//                    Integer cellId = cell.getId();
//                    List<VehicleInfo> vehicleInfos = GlobalMemory.vehicleInfoMap.values().stream()
//                            .filter(vehicle -> cellId.equals(vehicle.getCurrentCellId()) && finalVehicleType.equals(vehicle.getVehicleType())).collect(Collectors.toList());
//                    if (!CollectionUtils.isEmpty(vehicleInfos)){
//                        vehicleInfo = vehicleInfos.get(0);
//                        rmsLogService.debug(siteId,"站点前的小车编码[{}]",vehicleInfo.getVehicleCode());
//                    }
//                }
//                if (vehicleInfo != null){
//                    VehicleTask taskFromExecuteByvehicleCode = siteMemory.getTaskFromExecuteByvehicleCode(vehicleInfo.getVehicleCode(), vehicleInfo.getAdapterType());
//                    if (taskFromExecuteByvehicleCode != null){ //小车有任务，跳过
//                        return;
//                    }else { //没任务的话选择这个小车
//                        sorterGoodsPutDTO.setVehicleCode(vehicleInfo.getVehicleCode());
//                    }
//                }
                Integer totalCount = loadTaskCountMap.get(load.getLoadCode());
                if (totalCount == null){ //新的载具，原数据清空
                    loadTaskCountMap.clear();
                }
                if (totalCount != null && totalCount >= sorterGoodsPutDTO.getChangeLoadCount()){
                    if (!loadTaskCountMap.containsKey("isSendLoad")){
                        StationTask stationTask = new StationTask();
                        stationTask.setStationCode(sorterGoodsPutDTO.getTargetStationCode());
                        stationTask.setLoadIsFull(true);
                        stationTask.setSiteId(siteId);
                        stationTask = buildLoadStationTask(siteId, stationTask);
                        saveStationTask(stationTask);
                        loadTaskCountMap.put("isSendLoad",1);
                    }
                    rmsLogService.debug(siteId, "发送分拣抛货任务同一个货架[{}]已经达到[{}]次,总次数[{}]", load.getLoadCode(),sorterGoodsPutDTO.getChangeLoadCount(), totalCount);
                    return;
                }
                VehicleTask vehicleTask = deliverTask(siteId, sorterGoodsPutDTO);
                if (vehicleTask != null){
                    totalCount ++;
                    loadTaskCountMap.put(load.getLoadCode(), totalCount);
                    rmsLogService.debug(siteId, "发送分拣抛货任务成功过,货架[{}],发送任务次数[{}]", load.getLoadCode(), totalCount);
                }
            }else {
                VehicleTask vehicleTask = deliverTask(siteId, sorterGoodsPutDTO);
                if(vehicleTask != null){
                    loadTaskCountMap.put(load.getLoadCode(), 1);
                    rmsLogService.debug(siteId, "发送分拣抛货任务成功过,货架[{}],发送第一次", load.getLoadCode());
                }
            }
        }
    }
}
