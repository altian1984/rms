package com.dao.resource.service;

import com.dao.entity.action.ActionModel;
import com.dao.entity.device.action.DeviceActionFlowStatus;
import com.dao.entity.device.action.DeviceActionOperateFlow;
import com.dao.memory.GlobalMemory;
import com.dao.program.NashornService;
import com.dao.resource.entity.*;
import com.dao.resource.repository.TriggerObjectRepository;
import com.dao.simulator.service.SimulatorConfigService;
import com.dao.util.Constant;
import com.dao.vertx.VerticleAbstractHandler;
import com.dao.vertx.VerticleService;
import com.google.gson.reflect.TypeToken;
import com.dao.api.DataApi;
import com.dao.api.DataApiRepository;
import com.dao.common.BaseResult;
import com.dao.common.log.RMSLogService;
import com.dao.entity.load.Load;
import com.dao.entity.resource.ResourceType;
import com.dao.entity.storage.Storage;
import com.dao.entity.vehicle.VehicleInfo;
import com.dao.interceptor.UserThreadLocalManager;
import com.dao.matrixMap.MatrixMapService;
import com.dao.matrixMap.entity.Layout;
import com.dao.matrixMap.entity.logic.Station;
import com.dao.memory.CommonSiteMemory;
import com.dao.memory.CommonSiteMemoryManager;
import com.dao.memory.ThreadType;
import com.dao.resource.repository.CustomTaskTriggerRepository;
import com.dao.scene.custom.CustomTaskService;
import com.dao.scene.custom.dto.CustomTaskDTO;
import com.dao.sso.entity.User;
import com.dao.task.TaskService;
import com.dao.task.dto.VehicleTaskDTO;
import com.dao.task.entity.VehicleTask;
import com.dao.template.service.FormTemplateService;
import com.dao.util.MatrixMapUtil;
import com.dao.util.SpringUtil;
import com.dao.util.Util;
import com.dao.webhook.eventhanlder.FacePlusThrowErrorHandler;
import lombok.Synchronized;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.env.Environment;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.*;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.http.converter.HttpMessageConverter;
import org.springframework.http.converter.StringHttpMessageConverter;
import org.springframework.stereotype.Component;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestTemplate;

import javax.script.SimpleBindings;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.lang.reflect.Type;
import java.net.InetAddress;
import java.net.UnknownHostException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import static com.dao.webhook.service.WebHookService.Bearer;

@Component
@Slf4j
public class CustomTriggerService {
    private RMSLogService rmsLogService;

    @Autowired
    void initLog(RMSLogService rmsLogService) {
        rmsLogService.setLog(log);
        this.rmsLogService = rmsLogService;
    }

    @Autowired
    private CustomTaskTriggerRepository customTaskTriggerRepository;

    @Autowired
    private TriggerObjectRepository triggerObjectRepository;

    @Autowired
    private CommonSiteMemoryManager commonSiteMemoryManager;

    @Autowired
    private TaskService taskService;

    @Autowired
    private MatrixMapService mapService;

    @Autowired
    private CustomTaskService customTaskService;

    @Autowired
    private FormTemplateService formTemplateService;

    @Autowired
    private DataApiRepository dataApiRepository;

    @Autowired
    private Environment environment;

    @Autowired
    private RestTemplate restTemplate;

    @Autowired
    private VerticleService verticleService;

    private Map<String, List<StationData>> stationDataMap = new HashMap<>();

    private Map<String, List<String>> usedResource = new HashMap<>();

    Map<String, List<String>> paramCounts = new HashMap<>();

    @Value("${server.port}")
    private String port;

    @Autowired
    private CustomTriggerFunctionService customTriggerFunctionService;


    /**
     * 保存自定义任务触发器
     *
     * @param customTaskTriggers
     * @return
     */
    public List<CustomTaskTrigger> saveCustomTaskTrigger(List<CustomTaskTrigger> customTaskTriggers, Integer siteId) {
        for (CustomTaskTrigger customTaskTrigger : customTaskTriggers) {
            if (!StringUtils.isEmpty(customTaskTrigger.getId())) {
                CustomTaskTrigger taskTrigger = customTaskTriggerRepository.findById(customTaskTrigger.getId()).orElse(null);
                if (taskTrigger != null) {
                    customTaskTrigger.setCreateTime(taskTrigger.getCreateTime());
                }
            }

            if (customTaskTrigger.getId() != null) {
                customTaskTrigger.setUpdatedByUser(UserThreadLocalManager.getUserName());
            } else {
                customTaskTrigger.setCreatedByUser(UserThreadLocalManager.getUserName());
            }
            customTaskTrigger.setSiteId(siteId);
        }
        List<CustomTaskTrigger> saveResults = customTaskTriggerRepository.saveAll(customTaskTriggers);
        //保存数据库重新把触发器任务加载到内存
        if(!CollectionUtils.isEmpty(saveResults)){
            CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
            commonSiteMemory.saveCustomTaskTrigger(saveResults);
        }

        return saveResults;
    }

    /**
     * 根据状态获取所有的任务触发器
     *
     * @return
     */
    public List<CustomTaskTrigger> getAllCustomTaskTrigger(String status, Integer siteId) {
        List<CustomTaskTrigger> allCustomTaskTrigger = null;
        if (status == null) {
            allCustomTaskTrigger = customTaskTriggerRepository.findAllBySiteId(siteId);
            CommonSiteMemory siteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
            //siteMemory.saveCustomTaskTrigger(allCustomTaskTrigger);
        } else {
            allCustomTaskTrigger = customTaskTriggerRepository.findAllByStatus(status);
        }
        allCustomTaskTrigger = allCustomTaskTrigger.stream().filter(customTaskTrigger -> customTaskTrigger.getSiteId().equals(siteId)).collect(Collectors.toList());

        if (!CollectionUtils.isEmpty(allCustomTaskTrigger)) {
            CommonSiteMemory siteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
            for (CustomTaskTrigger customTaskTrigger : allCustomTaskTrigger) {
                Integer triggerFinishCountById = siteMemory.getTriggerFinishCountById(customTaskTrigger.getId());
                if (triggerFinishCountById != null) {
                    customTaskTrigger.setFinishedCount(triggerFinishCountById);
                }
            }
        }
        allCustomTaskTrigger.sort(Comparator.comparing(CustomTaskTrigger::getCreateTime).reversed());
        return allCustomTaskTrigger;
    }

    /**
     * 根据id删除任务触发器
     *
     * @param ids
     */
    public void deleteCustomTaskTriggerById(List<String> ids, Integer siteId) {
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        for (String id : ids) {
            customTaskTriggerRepository.deleteById(id);
            commonSiteMemory.getCustomTaskTriggerList().remove(id);
        }
    }

    /**
     * 任务触发器线程
     *
     * @param idsAndStatus
     * @param siteId
     */
    public void customTrigger(Map<String, String> idsAndStatus, Integer siteId) {
        Set<String> ids = idsAndStatus.keySet();
        LocalDateTime nowTime = LocalDateTime.now();
        CommonSiteMemory siteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        List<CustomTaskTrigger> customTriggerBySiteId = siteMemory.getAllCustomTaskTrigger();
        if (CollectionUtils.isEmpty(customTriggerBySiteId)) {
            customTriggerBySiteId = customTaskTriggerRepository.findAllBySiteId(siteId);
            siteMemory.saveCustomTaskTrigger(customTriggerBySiteId);
        }
        for (String id : ids) {
            CustomTaskTrigger customTaskTrigger = siteMemory.getCustomTaskTriggerById(id);
            String status = idsAndStatus.get(id);
            if ("start".equals(status)) {
                rmsLogService.info(siteId, "触发器开启");
                if ("end".equals(customTaskTrigger.getStatus())) {
                    customTaskTrigger.setFinishedCount(0);
                    //开始的时候把倍速模拟的数据重置
                    Integer speedValue = formTemplateService.getParamValue(siteId, "All", "speedValue", 1);
                    customTaskTrigger.setSimulatorStartTime(nowTime);
                    customTaskTrigger.setRoundTaskCount(0);
                    customTaskTrigger.setFinishedTasks(0);
                    customTaskTrigger.setSimulatorEndTime(nowTime.plusSeconds(60 * 60 / speedValue));
                    customTaskTrigger.setRoundTimes(nowTime.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));
                }
            } else if ("pause".equals(status)) { //暂停触发器不触发任务，新建任务继续做，只改变触发器状态
                //this.triggerPause(customCodes, siteId);
            } else if ("end".equals(status)) { //结束触发器新建任务继续做，改变触发器状态
                rmsLogService.info(siteId, "触发器关闭");
                customTriggerThread(siteId);
                customTaskTrigger.setFinishTime(nowTime);
//                        customTaskTrigger.setSimulatorStartTime(null);
                customTaskTrigger.setRoundTaskCount(0);
                customTaskTrigger.setRoundTimes(null);
                //把触发器站点数据清空
                List<String> customTaskCodes = customTaskTrigger.getCodes();
                if (!CollectionUtils.isEmpty(customTaskCodes)) {
                    customTaskCodes.forEach(customCode -> {
                        List<StationData> stationDataList = stationDataMap.get(customCode + "_" + customTaskTrigger.getId());
                        if (!CollectionUtils.isEmpty(stationDataList)) {
                            stationDataList.forEach(stationData -> {
                                stationData.setFinishSendTimes(0l);
                                stationData.setLastTaskSendTime(null);
                            });
                        }
                    });
                }
            }
            customTaskTrigger.setStatus(status);
            customTaskTrigger.setLastSendTime(null);
            customTaskTrigger.setOperator(UserThreadLocalManager.getUserName());
            customTaskTrigger.setOperateTime(nowTime);
            List<String> taskLink = new ArrayList<>();
            taskLink.add(UserThreadLocalManager.getUserName());
            taskLink.add(customTaskTrigger.getName());
            customTaskTrigger.setTaskLink(taskLink);
            //保存触发器数据到内存
            siteMemory.saveOneCustomTaskTrigger(customTaskTrigger);
        }
        //改变数据库触发器状态
        customTaskTriggerRepository.saveAll(customTriggerBySiteId);
        rmsLogService.info(siteId, "platForm准备启动Site[{}]任务触发器线程", siteId);
        customTriggerThread(siteId);
    }

    /**
     * 任务触发器线程
     *
     * @param id
     * @param siteId
     */
    public void customTrigger(String id, Integer siteId, Boolean isOpen, User user) {
        CommonSiteMemory siteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        List<CustomTaskTrigger> customTriggerBySiteId = siteMemory.getAllCustomTaskTrigger();
        if (!CollectionUtils.isEmpty(customTriggerBySiteId)) {
            for (CustomTaskTrigger customTaskTrigger : customTriggerBySiteId) {
                if (id.equals(customTaskTrigger.getId())) {
                    String status = "start";
                    if (isOpen == null || !isOpen) {
                        status = "pause";
                    }
                    customTaskTrigger.setStatus(status);
                    customTaskTrigger.setFinishedCount(0);
                    customTaskTrigger.setLastSendTime(null);
                    List<String> customCodes = customTaskTrigger.getCodes();
                    if ("pause".equals(status)) {
                        this.triggerPause(customCodes, siteId);
                    }
                }
            }
            //改变数据库触发器状态
            customTaskTriggerRepository.saveAll(customTriggerBySiteId);
        }

        customTriggerThread(siteId);
    }

    public void customTriggerThread(Integer siteId) {
        if (siteId == null) {
            return;
        }
        if (!verticleService.hasVerticle(siteId, ThreadType.TASK_TRIGGER.toString())) {
            verticleService.addVerticle(siteId, ThreadType.TASK_TRIGGER.toString(),
                    new VerticleAbstractHandler(siteId, 10, true, () -> executeTrigger(siteId)));
        }
    }

    /**
     * 触发器执行
     *
     * @param siteId
     */
    public void executeTrigger(Integer siteId) {
        CommonSiteMemory siteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        if (commonSiteMemoryManager.isSystemLock()) {
            if (!CollectionUtils.isEmpty(paramCounts)) {
                for (Map.Entry<String, List<String>> tasks : paramCounts.entrySet()) {
                    String key = tasks.getKey();
                    List<String> taskIds = tasks.getValue();
                    if (!CollectionUtils.isEmpty(taskIds)) {
                        taskIds = taskIds.stream().filter(taskId -> {
                            VehicleTask task = siteMemory.getTaskFromPipelineByTaskId(taskId);
                            if (task != null) {
                                return true;
                            }
                            task = siteMemory.getTaskFromExecute(taskId);
                            if (task != null) {
                                return true;
                            }
                            return false;
                        }).collect(Collectors.toList());
                        paramCounts.put(key, taskIds);
                    }
                }
            }
            List<CustomTaskTrigger> allCustomTaskTrigger = siteMemory.getAllCustomTaskTrigger();

            //更新仿真信息
            for (CustomTaskTrigger customTaskTrigger : allCustomTaskTrigger) {
                try {
                    if (CustomTaskTriggerType.task.equals(customTaskTrigger.getTriggerType())) {
                        this.triggerTaskModel(customTaskTrigger, siteId);
                    } else if (CustomTaskTriggerType.station.equals(customTaskTrigger.getTriggerType())) {
                        this.triggerStationModel(customTaskTrigger, siteId);
                    } else if (CustomTaskTriggerType.api.equals(customTaskTrigger.getTriggerType())) {
                        //触发快捷接口
                        this.triggerFastApiModel(customTaskTrigger, siteId);
                    } else if (CustomTaskTriggerType.custom.equals(customTaskTrigger.getTriggerType())) {
                        //触发自定义触发器
                        this.triggerCustomTriggerModel(customTaskTrigger, siteId);
                    }
                } catch (Exception e) {
                    rmsLogService.error(siteId, "触发器出现异常[{}]", Util.getExceptionInfo(e));
                }
            }

        }
    }


    /**
     * 加载触发器到内存
     */
    public void loadTrigger(Integer siteId) {
        List<CustomTaskTrigger> allCustomTaskTrigger = customTaskTriggerRepository.findAll();
        List<CustomTaskTrigger> triggerList = new ArrayList<>();
        for (CustomTaskTrigger customTaskTrigger : allCustomTaskTrigger) {
            Integer taskSiteId = customTaskTrigger.getSiteId();
            if (siteId.equals(taskSiteId)) {
                triggerList.add(customTaskTrigger);
            }
        }
        CommonSiteMemory siteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        siteMemory.saveCustomTaskTrigger(triggerList);
    }

    /**
     * 触发器暂停
     *
     * @param codes
     * @param siteId
     */
    public void triggerPause(List<String> codes, Integer siteId) {
        //pipeline的任务取消掉
        CommonSiteMemory siteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        List<VehicleTask> allPipelineTaskList = siteMemory.getAllPipelineTaskList();
        List<VehicleTask> pipelineTask = allPipelineTaskList.stream().filter(agvTask -> codes.contains(agvTask.getCustomCode())).collect(Collectors.toList());
        List<String> taskIdList = pipelineTask.stream().map(task -> task.getTaskId()).collect(Collectors.toList());
        VehicleTaskDTO vehicleTaskDTO = new VehicleTaskDTO();
        vehicleTaskDTO.setSiteId(siteId);
        vehicleTaskDTO.setTaskIdList(taskIdList);
        taskService.cancelTask(vehicleTaskDTO);
    }

    /**
     * 触发器停止
     *
     * @param codes
     * @param siteId
     */
    public void triggerStop(List<String> codes, Integer siteId) {
        //先取消pipeline的任务
        this.triggerPause(codes, siteId);
        CommonSiteMemory siteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        List<VehicleTask> allExecuteTaskList = siteMemory.getAllExecuteTaskList();
        List<VehicleTask> executeTask = allExecuteTaskList.stream().filter(agvTask -> codes.contains(agvTask.getCustomCode())).collect(Collectors.toList());
        List<String> taskIdList = executeTask.stream().map(task -> task.getTaskId()).collect(Collectors.toList());
        VehicleTaskDTO vehicleTaskDTO = new VehicleTaskDTO();
        vehicleTaskDTO.setSiteId(siteId);
        vehicleTaskDTO.setTaskIdList(taskIdList);
        taskService.cancelTask(vehicleTaskDTO);
    }

    /**
     * 获取自定义任务数量
     *
     * @param siteId
     * @param customCode
     * @return
     */
    public long getCustomTaskCount(Integer siteId, String customCode, String createCode) {
        CommonSiteMemory siteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        List<VehicleTask> pipelineTask = siteMemory.getPipelineTaskByCustomCode(customCode);
        long pipelineCount = pipelineTask.stream().filter(vehicleTask -> createCode.equals(vehicleTask.getTriggerId())).count();
        List<VehicleTask> executeTask = siteMemory.getExecuteTaskByCustomCode(customCode);
        long executeCount = executeTask.stream().filter(vehicleTask -> createCode.equals(vehicleTask.getTriggerId())).count();
        return pipelineCount + executeCount;
    }


    /**
     * 触发普通任务模式
     */
    private void triggerTaskModel(CustomTaskTrigger customTaskTrigger, Integer siteId) {
        CommonSiteMemory siteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        Long lastSendTime = customTaskTrigger.getLastSendTime();
        long currentTime = System.currentTimeMillis();
        Double timeInterval = customTaskTrigger.getTimeInterval() * 1000;

        if ("start".equals(customTaskTrigger.getStatus())) {
            Object simulatorConfigService = SpringUtil.getBean(Constant.SIMULATOR_HANDLER + Constant.CONFIG);
            if (simulatorConfigService != null) {
                Integer speedValue = ((SimulatorConfigService) simulatorConfigService).getSpeedValue(siteId);
                timeInterval = timeInterval / speedValue;
            }

            if (lastSendTime == null || currentTime - lastSendTime >= timeInterval) {
                Integer sendSize = customTaskTrigger.getSendTaskSize();
                if (sendSize == null) {
                    sendSize = 1;
                }
                for (int i = 0; i < sendSize; i++) {
                    Integer finishedCount = customTaskTrigger.getFinishedCount();
                    Integer roundTaskCount = customTaskTrigger.getRoundTaskCount(); //轮次下发个数
                    Long endTime = null;
                    if (customTaskTrigger.getEndTime() != null) {
                        ZoneId zoneId = ZoneId.systemDefault();
                        endTime = Date.from(customTaskTrigger.getEndTime().atZone(zoneId).toInstant()).getTime();
                    }
                    if ((customTaskTrigger.getTotalCount() == null || finishedCount < customTaskTrigger.getTotalCount()) && (endTime == null || currentTime <= endTime)) {
                        //仿真模拟开着才需要看期望任务数
                        Boolean simulatorStatus = siteMemory.getSimulatorStatus();
                        Boolean arriveExpectTask;
                        if (simulatorStatus) {
                            if (customTaskTrigger.getExpectTaskCount() == null || customTaskTrigger.getExpectTaskCount() == 0 || customTaskTrigger.getRoundTaskCount() < customTaskTrigger.getExpectTaskCount() + 1) {
                                arriveExpectTask = true;
                            } else {
                                arriveExpectTask = false;
                            }
                        } else {
                            arriveExpectTask = true;
                        }

                        if (arriveExpectTask) {
                            List<String> codes = customTaskTrigger.getCodes();
                            Map<String, List<VariableValue>> variableValues = customTaskTrigger.getVariableValues();
                            for (String executeCode : codes) {
                                long count = this.getCustomTaskCount(siteId, executeCode, customTaskTrigger.getId());
                                Integer limitCount = customTaskTrigger.getLimitCount();
                                if (limitCount != 0) {
                                    if (limitCount == null) {
                                        limitCount = 10;
                                    }
                                    if (count >= limitCount.intValue()) {
                                        continue;
                                    }
                                }
                                CustomTaskDTO customTaskDTO = new CustomTaskDTO();
                                customTaskDTO.setSiteId(siteId);
                                customTaskDTO.setCode(executeCode);
                                customTaskDTO.setCreateCode(customTaskTrigger.getOperator());
                                customTaskDTO.setCreateLink(customTaskTrigger.getTaskLink());
                                customTaskDTO.setTriggerId(customTaskTrigger.getId());
                                if (!CollectionUtils.isEmpty(variableValues)) {
                                    for (String customTaskCode : variableValues.keySet()) {
                                        List<VariableValue> variableValueList = variableValues.get(customTaskCode);
                                        Map<String, Object> params = new HashMap<>();
                                        Map<String, List<String>> batchParams = new HashMap<>();
                                        RandomParam putRandom = null;
                                        for (VariableValue variableValue : variableValueList) {
                                            params.put(variableValue.getVariableName(),variableValue.getVariableValue());
//                                            String randomResource = null;
//                                            if (variableValue.getVariableName().equals("putLocationId")) {
//                                                List<RandomParam> randomParams = RadomUtil.randomParamMap.get(siteId);
//                                                if (CollectionUtils.isEmpty(randomParams)) {
//                                                    randomParams = RadomUtil.getRandomParamList();
//                                                }
//                                                if (!CollectionUtils.isEmpty(randomParams)) {
//                                                    if (putRandom == null) {
//                                                        List<RandomParam> results = randomParams.stream().filter(randomParam -> {
//                                                            String key = Util.createId(siteId, randomParam.getPutLocationId());
//                                                            List<String> taskIds = paramCounts.get(key);
//                                                            if (CollectionUtils.isEmpty(taskIds) || taskIds.size() <= 3) {
//                                                                return true;
//                                                            }
//                                                            return false;
//                                                        }).collect(Collectors.toList());
//                                                        Random random = new Random();
//                                                        putRandom = results.get(random.nextInt(results.size()));
//                                                        params.put(variableValue.getVariableName(), putRandom.getPutLocationId());
//                                                    } else if (params.get(variableValue.getVariableName()) == null) {
//                                                        params.put(variableValue.getVariableName(), putRandom.getPutLocationId());
//                                                    }
//                                                    continue;
//                                                }
//                                            }
//                                            if (variableValue.getVariableName().equals("fetchLocationId")) {
//                                                List<RandomParam> randomParams = RadomUtil.randomParamMap.get(siteId);
//                                                if (CollectionUtils.isEmpty(randomParams)) {
//                                                    randomParams = RadomUtil.getRandomParamList();
//                                                }
//                                                if (!CollectionUtils.isEmpty(randomParams)) {
//                                                    if (putRandom == null) {
//                                                        List<RandomParam> results = randomParams.stream().filter(randomParam -> {
//                                                            String key = Util.createId(siteId, randomParam.getPutLocationId());
//                                                            List<String> taskIds = paramCounts.get(key);
//                                                            if (CollectionUtils.isEmpty(taskIds) || taskIds.size() <= 3) {
//                                                                return true;
//                                                            }
//                                                            return false;
//                                                        }).collect(Collectors.toList());
//                                                        Random random = new Random();
//                                                        putRandom = results.get(random.nextInt(results.size()));
//                                                        params.put(variableValue.getVariableName(), putRandom.getFetchLocationId());
//                                                    } else if (params.get(variableValue.getVariableName()) == null) {
//                                                        params.put(variableValue.getVariableName(), putRandom.getFetchLocationId());
//                                                    }
//                                                    continue;
//                                                }
//                                            }
//                                            if ("fixed".equals(variableValue.getType())) {
//                                                if (customTaskCode.equals(executeCode)) {
//                                                    params.put(variableValue.getVariableName(), variableValue.getVariableValue());
//                                                }
//                                            } else if ("random".equals(variableValue.getType())) {
//                                                ResourceType variableType = variableValue.getVariableType();
//                                                List<String> replaceValues = null;
//                                                if (!CollectionUtils.isEmpty(variableValue.getVariableValue())) {
//                                                    replaceValues = Util.GSON.fromJson(Util.GSON.toJson(variableValue.getVariableValue()), new TypeToken<List<String>>() {
//                                                    }.getType());
//                                                }
//                                                if (!StringUtils.isEmpty(variableValue.getVariableType())) {
//                                                    switch (variableValue.getVariableType()) {
//                                                        case LOAD: //不是组就从给的值里面随机一个
//                                                        case CELL:
//                                                        case STORE:
//                                                        case VEHICLE:
//                                                        case ANGLE:
//                                                        case STATION:
//                                                            if (!CollectionUtils.isEmpty(replaceValues)) {
//                                                                String copyResource = Util.GSON.toJson(replaceValues);
//                                                                List<String> copyList = Util.GSON.fromJson(copyResource, new TypeToken<List<String>>() {
//                                                                }.getType());
//                                                                Random random = new Random();
//                                                                int replaceValueNum = copyList.size();
//                                                                List<String> useResource = usedResource.get(customTaskTrigger.getId() + variableValue.getVariableName());
//                                                                if (!CollectionUtils.isEmpty(useResource)) {
//                                                                    List<String> finalUseResource = useResource;
//                                                                    copyList.retainAll(copyList.stream().filter(resource -> !finalUseResource.contains(resource)).collect(Collectors.toList()));
//                                                                } else {
//                                                                    useResource = new ArrayList<>();
//                                                                }
//                                                                if (!copyList.isEmpty()) {
//                                                                    randomResource = copyList.get(random.nextInt(copyList.size()));
//                                                                    useResource.add(randomResource);
//                                                                } else {
//                                                                    useResource = new ArrayList<>();
//                                                                }
//
//                                                                if (useResource.size() == replaceValueNum) {
//                                                                    useResource.clear();
//                                                                }
//                                                                usedResource.put(customTaskTrigger.getId() + variableValue.getVariableName(), useResource);
//                                                            }
//                                                            break;
//                                                        case LOAD_GROUP: //载具组，从里面随机出一个载具
//                                                            List<String> loadIds = siteMemory.getResourceGroupMembersByCodes(replaceValues); //根据资源组的code获取组内成员
//                                                            List<Load> loads = new ArrayList<>();
//                                                            loadIds.forEach(loadId -> {
//                                                                Load load = siteMemory.getLoadById(loadId);
//                                                                if (load != null) {
//                                                                    loads.add(load);
//                                                                }
//                                                            });
//                                                            if (!CollectionUtils.isEmpty(loads)) {
//                                                                List<String> loadCodes = loads.stream().map(Load::getLoadCode).collect(Collectors.toList());
//                                                                String copyResource = Util.GSON.toJson(loadCodes);
//                                                                List<String> copyList = Util.GSON.fromJson(copyResource, new TypeToken<List<String>>() {
//                                                                }.getType());
//                                                                Random random = new Random();
//                                                                int loadNum = copyList.size();
//                                                                List<String> useResource = usedResource.get(customTaskTrigger.getId() + variableValue.getVariableName());
//                                                                if (!CollectionUtils.isEmpty(useResource)) {
//                                                                    List<String> finalUseResource = useResource;
//                                                                    copyList.retainAll(copyList.stream().filter(resource -> !finalUseResource.contains(resource)).collect(Collectors.toList()));
//                                                                } else {
//                                                                    useResource = new ArrayList<>();
//                                                                }
//                                                                if (!copyList.isEmpty()) {
//                                                                    randomResource = copyList.get(random.nextInt(copyList.size()));
//                                                                    useResource.add(randomResource);
//                                                                } else {
//                                                                    useResource = new ArrayList<>();
//                                                                }
//                                                                if (useResource.size() == loadNum) {
//                                                                    useResource.clear();
//                                                                }
//                                                                usedResource.put(customTaskTrigger.getId() + variableValue.getVariableName(), useResource);
//                                                            }
//                                                            break;
//                                                        case CELL_GROUP: //点位组，如果是批量模式，每个点位组随机一个点位发任务
//                                                            List<String> locationIds = siteMemory.getResourceGroupMembersByCodes(replaceValues);
////                                                        CachedMapDTO cachedMapDTO = siteMemory.getCachedMapDTO();
////                                                        MatrixMap map = cachedMapDTO.getMap();
////                                                        Map<String, Cell> cellMap = map.getCellMap();
////                                                        List<String> locationIds = new ArrayList<>();
////                                                        cellIds.forEach(cellId -> {
////                                                            Cell cell = cellMap.get(cellId);
////                                                            if(cell != null){
////                                                                locationIds.add(cell.getLocationId());
////                                                            }
////                                                        });
//                                                            if (!CollectionUtils.isEmpty(locationIds)) {
//                                                                String copyResource = Util.GSON.toJson(locationIds);
//                                                                List<String> copyList = Util.GSON.fromJson(copyResource, new TypeToken<List<String>>() {
//                                                                }.getType());
//                                                                Random random = new Random();
//                                                                int locationNum = copyList.size();
//                                                                List<String> useResource = usedResource.get(customTaskTrigger.getId() + variableValue.getVariableName());
//                                                                if (!CollectionUtils.isEmpty(useResource)) {
//                                                                    List<String> finalUseResource = useResource;
//                                                                    copyList.retainAll(copyList.stream().filter(resource -> !finalUseResource.contains(resource)).collect(Collectors.toList()));
//                                                                } else {
//                                                                    useResource = new ArrayList<>();
//                                                                }
//                                                                if (!copyList.isEmpty()) {
//                                                                    randomResource = copyList.get(random.nextInt(copyList.size()));
//                                                                    useResource.add(randomResource);
//                                                                } else {
//                                                                    useResource = new ArrayList<>();
//                                                                }
//                                                                if (useResource.size() == locationNum) {
//                                                                    useResource.clear();
//                                                                }
//                                                                usedResource.put(customTaskTrigger.getId() + variableValue.getVariableName(), useResource);
//                                                            }
//                                                            break;
//                                                        case STORE_GROUP:
//                                                            List<String> storageIds = siteMemory.getResourceGroupMembersByCodes(replaceValues);
//                                                            List<String> storagesCodes = new ArrayList<>();
//                                                            storageIds.forEach(storageId -> {
//                                                                Storage storage = siteMemory.getStorageById(storageId);
//                                                                if (storage != null) {
//                                                                    storagesCodes.add(storage.getCode());
//                                                                }
//                                                            });
//                                                            if (!CollectionUtils.isEmpty(storagesCodes)) {
//                                                                String copyResource = Util.GSON.toJson(storagesCodes);
//                                                                List<String> copyList = Util.GSON.fromJson(copyResource, new TypeToken<List<String>>() {
//                                                                }.getType());
//                                                                Random random = new Random();
//                                                                int storageNum = copyList.size();
//                                                                List<String> useResource = usedResource.get(customTaskTrigger.getId() + variableValue.getVariableName());
//                                                                if (!CollectionUtils.isEmpty(useResource)) {
//                                                                    List<String> finalUseResource = useResource;
//                                                                    copyList.retainAll(copyList.stream().filter(resource -> !finalUseResource.contains(resource)).collect(Collectors.toList()));
//                                                                } else {
//                                                                    useResource = new ArrayList<>();
//                                                                }
//                                                                if (!copyList.isEmpty()) {
//                                                                    randomResource = copyList.get(random.nextInt(copyList.size()));
//                                                                    useResource.add(randomResource);
//                                                                } else {
//                                                                    useResource = new ArrayList<>();
//                                                                }
//                                                                if (useResource.size() == storageNum) {
//                                                                    useResource.clear();
//                                                                }
//                                                                usedResource.put(customTaskTrigger.getId() + variableValue.getVariableName(), useResource);
//                                                            }
//                                                            break;
//                                                        case VEHICLE_GROUP:
//                                                            List<String> vehicleUniqueIds = siteMemory.getResourceGroupMembersByCodes(replaceValues);
//                                                            List<String> vehicleCodes = new ArrayList<>();
//                                                            Map<String, VehicleInfo> allVehicleInfoInSite = siteMemory.getVehicleInfoMap();
//                                                            vehicleUniqueIds.forEach(vehicleUniqueId -> {
//                                                                VehicleInfo vehicleInfo = allVehicleInfoInSite.get(vehicleUniqueId);
//                                                                if (vehicleInfo != null) {
//                                                                    vehicleCodes.add(vehicleInfo.getVehicleCode());
//                                                                }
//                                                            });
//                                                            if (!CollectionUtils.isEmpty(vehicleCodes)) {
//                                                                String copyResource = Util.GSON.toJson(vehicleCodes);
//                                                                List<String> copyList = Util.GSON.fromJson(copyResource, new TypeToken<List<String>>() {
//                                                                }.getType());
//                                                                Random random = new Random();
//                                                                int vehicleNum = copyList.size();
//                                                                List<String> useResource = usedResource.get(customTaskTrigger.getId() + variableValue.getVariableName());
//                                                                if (!CollectionUtils.isEmpty(useResource)) {
//                                                                    List<String> finalUseResource = useResource;
//                                                                    copyList.retainAll(copyList.stream().filter(resource -> !finalUseResource.contains(resource)).collect(Collectors.toList()));
//                                                                } else {
//                                                                    useResource = new ArrayList<>();
//                                                                }
//                                                                if (!copyList.isEmpty()) {
//                                                                    randomResource = copyList.get(random.nextInt(copyList.size()));
//                                                                    useResource.add(randomResource);
//                                                                } else {
//                                                                    useResource = new ArrayList<>();
//                                                                }
//                                                                if (useResource.size() == vehicleNum) {
//                                                                    useResource.clear();
//                                                                }
//                                                                usedResource.put(customTaskTrigger.getId() + variableValue.getVariableName(), useResource);
//                                                            }
//                                                            break;
//                                                        case STATION_GROUP:
//                                                            List<String> stationCodes = siteMemory.getResourceGroupMembersByCodes(replaceValues);
//                                                            if (!CollectionUtils.isEmpty(stationCodes)) {
//                                                                String copyResource = Util.GSON.toJson(stationCodes);
//                                                                List<String> copyList = Util.GSON.fromJson(copyResource, new TypeToken<List<String>>() {
//                                                                }.getType());
//                                                                Random random = new Random();
//                                                                int vehicleNum = copyList.size();
//                                                                List<String> useResource = usedResource.get(customTaskTrigger.getId() + variableValue.getVariableName());
//                                                                if (!CollectionUtils.isEmpty(useResource)) {
//                                                                    List<String> finalUseResource = useResource;
//                                                                    copyList.retainAll(copyList.stream().filter(resource -> !finalUseResource.contains(resource)).collect(Collectors.toList()));
//                                                                } else {
//                                                                    useResource = new ArrayList<>();
//                                                                }
//                                                                if (!copyList.isEmpty()) {
//                                                                    randomResource = copyList.get(random.nextInt(copyList.size()));
//                                                                    useResource.add(randomResource);
//                                                                } else {
//                                                                    useResource = new ArrayList<>();
//                                                                }
//                                                                if (useResource.size() == vehicleNum) {
//                                                                    useResource.clear();
//                                                                }
//                                                                usedResource.put(customTaskTrigger.getId() + variableValue.getVariableName(), useResource);
//                                                            }
//                                                            break;
//                                                    }
//                                                } else {
//                                                    if (!CollectionUtils.isEmpty(replaceValues)) {
//                                                        Random random = new Random();
//                                                        int replaceValueNum = replaceValues.size();
//                                                        randomResource = replaceValues.get(random.nextInt(replaceValueNum));
//                                                    }
//                                                }
//
//                                                params.put(variableValue.getVariableName(), randomResource);
//                                            } else if ("batch".equals(variableValue.getType())) {
//                                                if (ResourceType.CELL_GROUP.equals(variableValue.getVariableType())) {
//                                                    List<String> variableList = variableValue.getVariableValue();
//                                                    List<String> batchParamsList = new ArrayList<>();
//                                                    for (String cellGroupCode : variableList) {
//                                                        List<String> cellIds = siteMemory.getResourceGroupMembersByCode(cellGroupCode);
//                                                        String copyResource = Util.GSON.toJson(cellIds);
//                                                        List<String> copyList = Util.GSON.fromJson(copyResource, new TypeToken<List<String>>() {
//                                                        }.getType());
//                                                        Random random = new Random();
//                                                        int cellNum = copyList.size();
//                                                        List<String> useResource = usedResource.get(customTaskTrigger.getId() + variableValue.getVariableName() + cellGroupCode);
//                                                        if (!CollectionUtils.isEmpty(useResource)) {
//                                                            List<String> finalUseResource = useResource;
//                                                            copyList.retainAll(copyList.stream().filter(resource -> !finalUseResource.contains(resource)).collect(Collectors.toList()));
//                                                        } else {
//                                                            useResource = new ArrayList<>();
//                                                        }
//                                                        rmsLogService.debug(siteId, "触发器[" + customTaskTrigger.getId() + "]copyList的size" + copyList.size());
//                                                        if (!copyList.isEmpty()) {
//                                                            randomResource = copyList.get(random.nextInt(copyList.size()));
//                                                            useResource.add(randomResource);
//                                                        } else {
//                                                            useResource = new ArrayList<>();
//                                                        }
//                                                        if (useResource.size() == cellNum) {
//                                                            useResource.clear();
//                                                        }
//                                                        usedResource.put(customTaskTrigger.getId() + variableValue.getVariableName() + cellGroupCode, useResource);
//                                                        batchParamsList.add(randomResource);
//                                                    }
//                                                    batchParams.put(variableValue.getVariableName(), batchParamsList);
//                                                }
//                                            }

                                        }
                                        customTaskDTO.setParams(params);
                                        if (CollectionUtils.isEmpty(batchParams)) {
                                            try {
                                                VehicleTask vehicleTask = customTaskService.runCustomTask(customTaskDTO);

                                                if (!siteMemory.getIsWarmUp()) {
                                                    finishedCount += 1;
                                                    roundTaskCount += 1;
                                                }
                                                if (putRandom != null) {
                                                    String key = Util.createId(siteId, putRandom.getPutLocationId());
                                                    List<String> taskIds = paramCounts.get(key);
                                                    if (CollectionUtils.isEmpty(taskIds)) {
                                                        taskIds = new ArrayList<>();
                                                    }
                                                    taskIds.add(vehicleTask.getTaskId());
                                                    paramCounts.put(key, taskIds);
                                                    rmsLogService.debug(siteId, "putLocationId[{}]创建任务[{}],当前任务总数[{}]", putRandom.getPutLocationId(), vehicleTask.getTaskId(), taskIds.size());
                                                }
                                                customTaskTrigger.setFinishedCount(finishedCount);
                                                customTaskTrigger.setRoundTaskCount(roundTaskCount);
                                                customTaskTrigger.setLastSendTime(System.currentTimeMillis());
                                                siteMemory.saveOneCustomTaskTrigger(customTaskTrigger);
                                                customTaskTriggerRepository.save(customTaskTrigger);
                                                rmsLogService.info(siteId, "触发器" + customTaskTrigger.getName() + "触发了自定义任务" + customTaskCode + "并发送了一条任务" + vehicleTask.getTaskId());
                                            } catch (Exception e) {

                                            }
                                        } else { //点位组批量模式
                                            for (String paramName : batchParams.keySet()) {
                                                List<String> resourceList = batchParams.get(paramName);
                                                for (String resource : resourceList) {
                                                    params.put(paramName, resource);
                                                    Map<String, Object> variableParams = new HashMap<>();
                                                    variableParams.putAll(params);
                                                    customTaskDTO.setParams(variableParams);
                                                    try {
                                                        VehicleTask vehicleTask = customTaskService.runCustomTask(customTaskDTO);
                                                        if (!siteMemory.getIsWarmUp()) {
                                                            finishedCount += 1;
                                                            roundTaskCount += 1;
                                                        }
                                                        if (putRandom != null) {
                                                            String key = Util.createId(siteId, putRandom.getPutLocationId());
                                                            List<String> taskIds = paramCounts.get(key);
                                                            if (CollectionUtils.isEmpty(taskIds)) {
                                                                taskIds = new ArrayList<>();
                                                            }
                                                            taskIds.add(vehicleTask.getTaskId());
                                                            paramCounts.put(key, taskIds);
                                                        }

                                                        rmsLogService.info(siteId, "触发器" + customTaskTrigger.getName() + "触发了自定义任务" + customTaskCode + "并发送了一条任务" + vehicleTask.getTaskId());
                                                    } catch (Exception e) {

                                                    }
                                                }
                                                customTaskTrigger.setFinishedCount(finishedCount);
                                                customTaskTrigger.setRoundTaskCount(roundTaskCount);
                                                customTaskTrigger.setLastSendTime(System.currentTimeMillis());
                                                siteMemory.saveOneCustomTaskTrigger(customTaskTrigger);
                                                customTaskTriggerRepository.save(customTaskTrigger);
                                            }
                                        }
                                    }
                                } else { //没有编辑变量，把自定义任务直接发出去
                                    try {
                                        VehicleTask vehicleTask = customTaskService.runCustomTask(customTaskDTO);
                                        if (!siteMemory.getIsWarmUp()) {
                                            finishedCount += 1;
                                            roundTaskCount += 1;
                                        }
                                        rmsLogService.info(siteId, "触发器" + customTaskTrigger.getName() + "没有配置变量，触发了自定义任务" + executeCode + "并发送了一条任务" + vehicleTask.getTaskId());
                                        customTaskTrigger.setFinishedCount(finishedCount);
                                        customTaskTrigger.setRoundTaskCount(roundTaskCount);
                                        customTaskTrigger.setLastSendTime(System.currentTimeMillis());
                                        siteMemory.saveOneCustomTaskTrigger(customTaskTrigger);
                                        customTaskTriggerRepository.save(customTaskTrigger);
                                    } catch (Exception exception) {
                                        rmsLogService.error(siteId, "触发器触发没有配置变量的任务自定义任务[{}]出现异常[{}]", executeCode, Util.getExceptionInfo(exception));
                                    }

                                }
                            }
                        }
                    } else {
                        if (!siteMemory.getSimulatorStatus()) {
                            //正常结束，将触发器状态置为end
                            customTaskTrigger.setStatus("end");
                            //customTaskTrigger.setFinishedCount(0);
                            customTaskTrigger.setLastSendTime(null);
                            customTaskTrigger.setFinishTime(LocalDateTime.now());
                            siteMemory.saveOneCustomTaskTrigger(customTaskTrigger);
                            customTaskTriggerRepository.save(customTaskTrigger);
                            rmsLogService.info(siteId, "线程正常，触发器" + customTaskTrigger.getName() + "触发任务结束");
                        }
                    }
                }
            }
        }
    }

    /**
     * 触发站点模式的任务
     *
     * @param customTaskTrigger
     * @param siteId
     */
    private void triggerStationModel(CustomTaskTrigger customTaskTrigger, Integer siteId) {
        CommonSiteMemory siteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        long currentTime = System.currentTimeMillis();

        if ("start".equals(customTaskTrigger.getStatus())) {
            Integer speedValue;
            Object simulatorConfigService = SpringUtil.getBean(Constant.SIMULATOR_HANDLER + Constant.CONFIG);
            if (simulatorConfigService != null) {
                speedValue = ((SimulatorConfigService) simulatorConfigService).getSpeedValue(siteId);
            } else {
                speedValue = 1;
            }

            Integer finishedCount = customTaskTrigger.getFinishedCount();
            Integer roundTaskCount = customTaskTrigger.getRoundTaskCount(); //轮次下发个数
            Long endTime = null;
            if (customTaskTrigger.getEndTime() != null) {
                ZoneId zoneId = ZoneId.systemDefault();
                endTime = Date.from(customTaskTrigger.getEndTime().atZone(zoneId).toInstant()).getTime();
            }
            if ((customTaskTrigger.getTotalCount() == null || finishedCount < customTaskTrigger.getTotalCount()) && (endTime == null || currentTime <= endTime)) {
                Boolean simulatorStatus = siteMemory.getSimulatorStatus();
                Boolean arriveExpectTask;
                if (simulatorStatus) {
                    if (customTaskTrigger.getExpectTaskCount() == null || customTaskTrigger.getExpectTaskCount() == 0 || customTaskTrigger.getRoundTaskCount() < customTaskTrigger.getExpectTaskCount() + 1) {
                        arriveExpectTask = true;
                    } else {
                        arriveExpectTask = false;
                    }
                } else {
                    arriveExpectTask = true;
                }
                if (arriveExpectTask) {
                    List<String> codes = customTaskTrigger.getCodes();
                    Map<String, List<VariableValue>> variableValues = customTaskTrigger.getVariableValues();
                    for (String executeCode : codes) {
                        long count = this.getCustomTaskCount(siteId, executeCode, customTaskTrigger.getId());
                        Integer limitCount = customTaskTrigger.getLimitCount();
                        if (limitCount != 0) {
                            if (count >= limitCount.intValue()) {
                                continue;
                            }
                        }
                        Layout layout = mapService.getCachedActiveMapBySiteId(siteId);
                        Map<String, Station> stringStationMap = MatrixMapUtil.getAllStations(layout);

                        if (!CollectionUtils.isEmpty(variableValues)) {
                            for (String customTaskCode : variableValues.keySet()) {
                                List<StationData> stationDataList = stationDataMap.get(customTaskCode + "_" + customTaskTrigger.getId());
                                List<VariableValue> variableValueList = variableValues.get(customTaskCode);
                                List<VariableValue> valueList = variableValueList.stream().filter(variableValue -> "batch".equals(variableValue.getType())).collect(Collectors.toList());
                                if (CollectionUtils.isEmpty(valueList)) {
                                    rmsLogService.info(siteId, "触发器" + customTaskTrigger.getName() + "站点模式没有批量的站点");
                                    return;
                                }
                                List<String> stationCodeList = new ArrayList<>();
                                if (CollectionUtils.isEmpty(stationDataList)) {//站点数据空的，触发器刚开始
                                    stationDataList = new ArrayList<>();
                                    for (VariableValue variableValue : variableValueList) {
                                        List<StationData> finalStationDataList = stationDataList;
                                        if (ResourceType.STATION.equals(variableValue.getVariableType())) {
                                            List<String> value = variableValue.getVariableValue();
                                            value.forEach(stationCode -> {
                                                StationData stationData = new StationData();

                                                stationData.setSendType(variableValue.getType());
                                                stationData.setStationCode(stationCode);
                                                Station station = stringStationMap.get(stationCode);
                                                Long frequency = station.getStationFrequency();
                                                stationData.setNeedSendTimes(frequency);
                                                //计算任务下发时间间隔
                                                long interval = 3600 / frequency * 1000;
                                                //double floor = Math.floor((double) (3600 / frequency));
                                                LocalDateTime endTimme = LocalDateTime.now().plusSeconds(3600);
                                                interval = interval / speedValue;
                                                endTimme = LocalDateTime.now().plusSeconds(3600 / speedValue);
                                                stationData.setSendInterval(interval);
                                                stationData.setEndTime(endTimme.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli());
                                                finalStationDataList.add(stationData);
                                            });
                                            stationCodeList.addAll(variableValue.getVariableValue());
                                        }

                                        if (ResourceType.STATION_GROUP.equals(variableValue.getVariableType())) {
                                            List<String> members = siteMemory.getResourceGroupMembersByCodes(variableValue.getVariableValue());
                                            members.forEach(stationCode -> {
                                                StationData stationData = new StationData();

                                                stationData.setSendType(variableValue.getType());
                                                stationData.setStationCode(stationCode);
                                                Station station = stringStationMap.get(stationCode.substring(0, stationCode.indexOf("_")));
                                                Long frequency = station.getStationFrequency();
                                                stationData.setNeedSendTimes(frequency);
                                                //计算任务下发时间间隔
                                                long interval = 3600 / frequency * 1000;
                                                //double floor = Math.floor((double) (3600 / frequency));
                                                LocalDateTime endTimme = LocalDateTime.now().plusSeconds(3600);
                                                interval = interval / speedValue;
                                                endTimme = LocalDateTime.now().plusSeconds(3600 / speedValue);
                                                stationData.setEndTime(endTimme.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli());
                                                stationData.setSendInterval(interval);
                                                finalStationDataList.add(stationData);
                                            });
                                            stationCodeList.addAll(members);
                                        }
                                    }
                                } else {
                                    //有站点数据 每次进来先看当前时间有没有超过一个小时，超过一个小时把下发的次数重置
                                    for (StationData stationData : stationDataList) {
                                        if (System.currentTimeMillis() > stationData.getEndTime()) {
                                            stationData.setFinishSendTimes(0l);
                                            LocalDateTime endTimme = LocalDateTime.now().plusSeconds(3600);
                                            endTimme = LocalDateTime.now().plusSeconds(3600 / speedValue);
                                            stationData.setEndTime(endTimme.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli());
                                        }
                                    }
                                }
                                stationDataMap.put(customTaskCode + "_" + customTaskTrigger.getId(), stationDataList);

                                //批量模式的站点
                                List<StationData> batchTypeStation = stationDataList.stream().filter(stationData -> "batch".equals(stationData.getSendType())).collect(Collectors.toList());
                                //随机模式站点
                                List<StationData> randomTypeStation = stationDataList.stream().filter(stationData -> "random".equals(stationData.getSendType())).collect(Collectors.toList());
                                for (StationData stationData : batchTypeStation) {
                                    Long sendTimes = stationData.getFinishSendTimes();
                                    Long needSendTimes = stationData.getNeedSendTimes();
                                    Long finishSendTimes = stationData.getFinishSendTimes();
                                    if (finishSendTimes >= needSendTimes) {
                                        continue;
                                    }
                                    Long lastTaskSendTime = stationData.getLastTaskSendTime();
                                    Long sendInterval = stationData.getSendInterval();
                                    if (lastTaskSendTime == null || currentTime - lastTaskSendTime >= sendInterval) {
                                        CustomTaskDTO customTaskDTO = new CustomTaskDTO();
                                        customTaskDTO.setTriggerId(customTaskTrigger.getId());
                                        customTaskDTO.setSiteId(siteId);
                                        customTaskDTO.setCode(executeCode);
                                        customTaskDTO.setCreateCode(customTaskTrigger.getOperator());
                                        customTaskDTO.setCreateLink(customTaskTrigger.getTaskLink());
                                        Map<String, Object> params = new HashMap<>();
                                        RandomParam putRandom = null;
                                        for (VariableValue variableValue : variableValueList) {
                                            if (variableValue.getVariableName().equals("putLocationId")) {
                                                List<RandomParam> randomParams = RadomUtil.randomParamMap.get(siteId);
                                                if (CollectionUtils.isEmpty(randomParams)) {
                                                    randomParams = RadomUtil.getRandomParamList();
                                                }
                                                if (!CollectionUtils.isEmpty(randomParams)) {
                                                    if (putRandom == null) {
                                                        List<RandomParam> results = randomParams.stream().filter(randomParam -> {
                                                            String key = Util.createId(siteId, randomParam.getPutLocationId());
                                                            List<String> taskIds = paramCounts.get(key);
                                                            if (CollectionUtils.isEmpty(taskIds) || taskIds.size() <= 3) {
                                                                return true;
                                                            }
                                                            return false;
                                                        }).collect(Collectors.toList());
                                                        Random random = new Random();
                                                        putRandom = results.get(random.nextInt(results.size()));
                                                        params.put(variableValue.getVariableName(), putRandom.getPutLocationId());
                                                    } else if (params.get(variableValue.getVariableName()) == null) {
                                                        params.put(variableValue.getVariableName(), putRandom.getPutLocationId());
                                                    }
                                                    continue;
                                                }
                                            }
                                            if (variableValue.getVariableName().equals("fetchLocationId")) {
                                                List<RandomParam> randomParams = RadomUtil.randomParamMap.get(siteId);
                                                if (CollectionUtils.isEmpty(randomParams)) {
                                                    randomParams = RadomUtil.getRandomParamList();
                                                }
                                                if (!CollectionUtils.isEmpty(randomParams)) {
                                                    if (putRandom == null) {
                                                        List<RandomParam> results = randomParams.stream().filter(randomParam -> {
                                                            String key = Util.createId(siteId, randomParam.getPutLocationId());
                                                            List<String> taskIds = paramCounts.get(key);
                                                            if (CollectionUtils.isEmpty(taskIds) || taskIds.size() <= 3) {
                                                                return true;
                                                            }
                                                            return false;
                                                        }).collect(Collectors.toList());
                                                        Random random = new Random();
                                                        putRandom = results.get(random.nextInt(results.size()));
                                                        params.put(variableValue.getVariableName(), putRandom.getFetchLocationId());
                                                    } else if (params.get(variableValue.getVariableName()) == null) {
                                                        params.put(variableValue.getVariableName(), putRandom.getFetchLocationId());
                                                    }
                                                    continue;
                                                }
                                            }
                                            if ("batch".equals(variableValue.getType()) && variableValue.getVariableValue().contains(stationData.getStationCode())) {//站点的
                                                params.put(variableValue.getVariableName(), stationData.getStationCode());
                                            }
                                            String randomResource = null;
                                            if ("fixed".equals(variableValue.getType())) {
                                                if (customTaskCode.equals(executeCode)) {
                                                    params.put(variableValue.getVariableName(), variableValue.getVariableValue());
                                                }
                                            } else if ("random".equals(variableValue.getType())) {
                                                List<String> replaceValues = null;
                                                if (!CollectionUtils.isEmpty(variableValue.getVariableValue())) {
                                                    replaceValues = Util.GSON.fromJson(Util.GSON.toJson(variableValue.getVariableValue()), new TypeToken<List<String>>() {
                                                    }.getType());
                                                }

                                                switch (variableValue.getVariableType()) {
                                                    case LOAD: //不是组就从给的值里面随机一个
                                                    case CELL:
                                                    case STORE:
                                                    case VEHICLE:
                                                    case ANGLE:
                                                        if (!CollectionUtils.isEmpty(replaceValues)) {
                                                            String copyResource = Util.GSON.toJson(replaceValues);
                                                            List<String> copyList = Util.GSON.fromJson(copyResource, new TypeToken<List<String>>() {
                                                            }.getType());
                                                            Random random = new Random();
                                                            int replaceValueNum = copyList.size();
                                                            List<String> useResource = usedResource.get(customTaskTrigger.getId() + variableValue.getVariableName());
                                                            if (!CollectionUtils.isEmpty(useResource)) {
                                                                List<String> finalUseResource = useResource;
                                                                copyList.retainAll(copyList.stream().filter(resource -> !finalUseResource.contains(resource)).collect(Collectors.toList()));
                                                            } else {
                                                                useResource = new ArrayList<>();
                                                            }
                                                            if (!copyList.isEmpty()) {
                                                                randomResource = copyList.get(random.nextInt(copyList.size()));
                                                                useResource.add(randomResource);
                                                            } else {
                                                                useResource = new ArrayList<>();
                                                            }
                                                            if (useResource.size() == replaceValueNum) {
                                                                useResource.clear();
                                                            }
                                                            usedResource.put(customTaskTrigger.getId() + variableValue.getVariableName(), useResource);
                                                        }
                                                        break;
                                                    case STATION: //随机的是站点，看站点有没有满足接收数量
                                                        List<StationData> notSatisfiedStation = randomTypeStation.stream().filter(station -> station.getFinishSendTimes() <= station.getNeedSendTimes()).collect(Collectors.toList());
                                                        if (!CollectionUtils.isEmpty(notSatisfiedStation)) {
                                                            String copyResource = Util.GSON.toJson(notSatisfiedStation);
                                                            List<StationData> copyList = Util.GSON.fromJson(copyResource, new TypeToken<List<StationData>>() {
                                                            }.getType());
                                                            Random random = new Random();
                                                            int stationNum = copyList.size();
                                                            StationData randomData = copyList.get(random.nextInt(copyList.size()));
                                                            randomData.setFinishSendTimes(randomData.getFinishSendTimes() + 1);

                                                            List<String> useResource = usedResource.get(customTaskTrigger.getId() + variableValue.getVariableName());
                                                            if (!CollectionUtils.isEmpty(useResource)) {
                                                                List<String> finalUseResource = useResource;
                                                                copyList.retainAll(copyList.stream().filter(station -> !finalUseResource.contains(station.getStationCode())).collect(Collectors.toList()));
                                                            } else {
                                                                useResource = new ArrayList<>();
                                                            }
                                                            //randomResource = replaceValues.get(random.nextInt(replaceValues.size()));
                                                            randomResource = randomData.getStationCode();
                                                            useResource.add(randomResource);
                                                            if (useResource.size() == stationNum) {
                                                                useResource.clear();
                                                            }
                                                            usedResource.put(customTaskTrigger.getId() + variableValue.getVariableName(), useResource);
                                                        }
                                                        break;
                                                    case LOAD_GROUP: //载具组，从里面随机出一个载具
                                                        List<String> loadIds = siteMemory.getResourceGroupMembersByCodes(replaceValues); //根据资源组的code获取组内成员
                                                        List<Load> loads = new ArrayList<>();
                                                        loadIds.forEach(loadId -> {
                                                            Load load = siteMemory.getLoadById(loadId);
                                                            if (load != null) {
                                                                loads.add(load);
                                                            }
                                                        });
                                                        if (!CollectionUtils.isEmpty(loads)) {
                                                            List<String> loadCodes = loads.stream().map(Load::getLoadCode).collect(Collectors.toList());
                                                            String copyResource = Util.GSON.toJson(loadCodes);
                                                            List<String> copyList = Util.GSON.fromJson(copyResource, new TypeToken<List<String>>() {
                                                            }.getType());
                                                            int loadNum = copyList.size();
                                                            Random random = new Random();
                                                            List<String> useResource = usedResource.get(customTaskTrigger.getId() + variableValue.getVariableName());
                                                            if (!CollectionUtils.isEmpty(useResource)) {
                                                                List<String> finalUseResource = useResource;
                                                                copyList.retainAll(copyList.stream().filter(resource -> !finalUseResource.contains(resource)).collect(Collectors.toList()));
                                                            } else {
                                                                useResource = new ArrayList<>();
                                                            }
                                                            if (!copyList.isEmpty()) {
                                                                randomResource = copyList.get(random.nextInt(copyList.size()));
                                                                useResource.add(randomResource);
                                                            } else {
                                                                useResource = new ArrayList<>();
                                                            }
                                                            if (useResource.size() == loadNum) {
                                                                useResource.clear();
                                                            }
                                                            usedResource.put(customTaskTrigger.getId() + variableValue.getVariableName(), useResource);
                                                        }
                                                        break;
                                                    case CELL_GROUP: //点位组，传的组里面随处一个LocationId
                                                        List<String> locationIds = siteMemory.getResourceGroupMembersByCodes(replaceValues);
//                                                        CachedMapDTO cachedMapDTO = siteMemory.getCachedMapDTO();
//                                                        MatrixMap map = cachedMapDTO.getMap();
//                                                        Map<String, Cell> cellMap = map.getCellMap();
//                                                        List<String> locationIds = new ArrayList<>();
//                                                        cellIds.forEach(cellId -> {
//                                                            Cell cell = cellMap.get(cellId);
//                                                            if(cell != null){
//                                                                locationIds.add(cell.getLocationId());
//                                                            }
//                                                        });
                                                        if (!CollectionUtils.isEmpty(locationIds)) {
                                                            String copyResource = Util.GSON.toJson(locationIds);
                                                            List<String> copyList = Util.GSON.fromJson(copyResource, new TypeToken<List<String>>() {
                                                            }.getType());
                                                            Random random = new Random();
                                                            int locationIdNum = copyList.size();
                                                            List<String> useResource = usedResource.get(customTaskTrigger.getId() + variableValue.getVariableName());
                                                            if (!CollectionUtils.isEmpty(useResource)) {
                                                                List<String> finalUseResource = useResource;
                                                                copyList.retainAll(copyList.stream().filter(resource -> !finalUseResource.contains(resource)).collect(Collectors.toList()));
                                                            } else {
                                                                useResource = new ArrayList<>();
                                                            }
                                                            if (!copyList.isEmpty()) {
                                                                randomResource = copyList.get(random.nextInt(copyList.size()));
                                                                useResource.add(randomResource);
                                                            } else {
                                                                useResource = new ArrayList<>();
                                                            }
                                                            if (useResource.size() == locationIdNum) {
                                                                useResource.clear();
                                                            }
                                                            usedResource.put(customTaskTrigger.getId() + variableValue.getVariableName(), useResource);
                                                        }
                                                        break;
                                                    case STORE_GROUP:
                                                        List<String> storageIds = siteMemory.getResourceGroupMembersByCodes(replaceValues);
                                                        List<String> storagesCodes = new ArrayList<>();
                                                        storageIds.forEach(storageId -> {
                                                            Storage storage = siteMemory.getStorageById(storageId);
                                                            if (storage != null) {
                                                                storagesCodes.add(storage.getCode());
                                                            }
                                                        });
                                                        if (!CollectionUtils.isEmpty(storagesCodes)) {
                                                            Random random = new Random();
                                                            String copyResource = Util.GSON.toJson(storagesCodes);
                                                            List<String> copyList = Util.GSON.fromJson(copyResource, new TypeToken<List<String>>() {
                                                            }.getType());
                                                            int storageNum = copyList.size();
                                                            List<String> useResource = usedResource.get(customTaskTrigger.getId() + variableValue.getVariableName());
                                                            if (!CollectionUtils.isEmpty(useResource)) {
                                                                List<String> finalUseResource = useResource;
                                                                copyList.retainAll(copyList.stream().filter(resource -> !finalUseResource.contains(resource)).collect(Collectors.toList()));
                                                            } else {
                                                                useResource = new ArrayList<>();
                                                            }
                                                            if (!copyList.isEmpty()) {
                                                                randomResource = copyList.get(random.nextInt(copyList.size()));
                                                                useResource.add(randomResource);
                                                            } else {
                                                                useResource = new ArrayList<>();
                                                            }
                                                            if (useResource.size() == storageNum) {
                                                                useResource.clear();
                                                            }
                                                            usedResource.put(customTaskTrigger.getId() + variableValue.getVariableName(), useResource);
                                                        }
                                                        break;
                                                    case VEHICLE_GROUP:
                                                        List<String> vehicleUniqueIds = siteMemory.getResourceGroupMembersByCodes(replaceValues);
                                                        List<String> vehicleCodes = new ArrayList<>();
                                                        Map<String, VehicleInfo> allVehicleInfoInSite = siteMemory.getVehicleInfoMap();
                                                        vehicleUniqueIds.forEach(vehicleUniqueId -> {
                                                            VehicleInfo vehicleInfo = allVehicleInfoInSite.get(vehicleUniqueId);
                                                            if (vehicleInfo != null) {
                                                                vehicleCodes.add(vehicleInfo.getVehicleCode());
                                                            }
                                                        });
                                                        if (!CollectionUtils.isEmpty(vehicleCodes)) {
                                                            String copyResource = Util.GSON.toJson(vehicleCodes);
                                                            List<String> copyList = Util.GSON.fromJson(copyResource, new TypeToken<List<String>>() {
                                                            }.getType());
                                                            Random random = new Random();
                                                            int vehicleNum = copyList.size();
                                                            List<String> useResource = usedResource.get(customTaskTrigger.getId() + variableValue.getVariableName());
                                                            if (!CollectionUtils.isEmpty(useResource)) {
                                                                List<String> finalUseResource = useResource;
                                                                copyList.retainAll(copyList.stream().filter(resource -> !finalUseResource.contains(resource)).collect(Collectors.toList()));
                                                            } else {
                                                                useResource = new ArrayList<>();
                                                            }
                                                            if (!copyList.isEmpty()) {
                                                                randomResource = copyList.get(random.nextInt(copyList.size()));
                                                                useResource.add(randomResource);
                                                            } else {
                                                                useResource = new ArrayList<>();
                                                            }
                                                            if (useResource.size() == vehicleNum) {
                                                                useResource.clear();
                                                            }
                                                            usedResource.put(customTaskTrigger.getId() + variableValue.getVariableName(), useResource);
                                                        }
                                                        break;
                                                    case STATION_GROUP:
                                                        List<StationData> noSatisfiedStation = randomTypeStation.stream().filter(station -> station.getFinishSendTimes() <= station.getNeedSendTimes()).collect(Collectors.toList());
                                                        if (!CollectionUtils.isEmpty(noSatisfiedStation)) {
                                                            String copyResource = Util.GSON.toJson(noSatisfiedStation);
                                                            List<StationData> copyList = Util.GSON.fromJson(copyResource, new TypeToken<List<StationData>>() {
                                                            }.getType());
                                                            Random random = new Random();
                                                            int stationNum = copyList.size();
                                                            StationData randomData = copyList.get(random.nextInt(copyList.size()));
                                                            randomData.setFinishSendTimes(randomData.getFinishSendTimes() + 1);

                                                            List<String> useResource = usedResource.get(customTaskTrigger.getId() + variableValue.getVariableName());
                                                            if (!CollectionUtils.isEmpty(useResource)) {
                                                                List<String> finalUseResource = useResource;
                                                                copyList.retainAll(copyList.stream().filter(station -> !finalUseResource.contains(station.getStationCode())).collect(Collectors.toList()));
                                                            } else {
                                                                useResource = new ArrayList<>();
                                                            }
                                                            randomResource = randomData.getStationCode();
                                                            useResource.add(randomResource);
                                                            if (useResource.size() == stationNum) {
                                                                useResource.clear();
                                                            }
                                                            usedResource.put(customTaskTrigger.getId() + variableValue.getVariableName(), useResource);
                                                        }
                                                        break;
                                                }
                                                params.put(variableValue.getVariableName(), randomResource);
                                            }
                                        }
                                        customTaskDTO.setParams(params);
                                        try {
                                            VehicleTask vehicleTask = customTaskService.runCustomTask(customTaskDTO);
                                            if (putRandom != null && vehicleTask != null) {
                                                String key = Util.createId(siteId, putRandom.getPutLocationId());
                                                List<String> taskIds = paramCounts.get(key);
                                                if (CollectionUtils.isEmpty(taskIds)) {
                                                    taskIds = new ArrayList<>();
                                                }
                                                taskIds.add(vehicleTask.getTaskId());
                                                paramCounts.put(key, taskIds);
                                                rmsLogService.debug(siteId, "putLocationId[{}]创建任务[{}],当前任务总数[{}]", putRandom.getPutLocationId(), vehicleTask.getTaskId(), taskIds.size());
                                            }
                                            if (!siteMemory.getIsWarmUp()) {
                                                sendTimes += 1;
                                                finishedCount += 1;
                                                roundTaskCount += 1;
                                            }
                                            stationData.setFinishSendTimes(sendTimes);
                                            stationData.setLastTaskSendTime(System.currentTimeMillis());
                                        } catch (Exception e) {

                                        }
                                    }
                                }
                            }
                        } else { //没有编辑变量，直接下发任务
                            CustomTaskDTO customTaskDTO = new CustomTaskDTO();
                            customTaskDTO.setTriggerId(customTaskTrigger.getId());
                            customTaskDTO.setSiteId(siteId);
                            customTaskDTO.setCode(executeCode);
                            customTaskDTO.setCreateCode(customTaskTrigger.getOperator());
                            customTaskDTO.setCreateLink(customTaskTrigger.getTaskLink());
                            VehicleTask vehicleTask = customTaskService.runCustomTask(customTaskDTO);
                            if (!siteMemory.getIsWarmUp()) {
                                finishedCount += 1;
                                roundTaskCount += 1;
                            }
                        }
                        customTaskTrigger.setFinishedCount(finishedCount);
                        customTaskTrigger.setRoundTaskCount(roundTaskCount);
                        customTaskTrigger.setLastSendTime(System.currentTimeMillis());
                    }
                }

            } else {
                if (!siteMemory.getSimulatorStatus()) {
                    //正常结束，将触发器状态置为end
                    customTaskTrigger.setStatus("end");
                    //customTaskTrigger.setFinishedCount(0);
                    customTaskTrigger.setLastSendTime(null);
                    customTaskTrigger.setFinishTime(LocalDateTime.now());
                    //把触发器站点数据清空
                    List<String> customCodes = customTaskTrigger.getCodes();
                    customCodes.forEach(customCode -> {
                        List<StationData> stationDataList = stationDataMap.get(customCode + "_" + customTaskTrigger.getId());
                        if (!CollectionUtils.isEmpty(stationDataList)) {
                            stationDataList.forEach(stationData -> {
                                stationData.setFinishSendTimes(0l);
                                stationData.setLastTaskSendTime(null);
                            });
                        }
                    });
                    rmsLogService.info(siteId, "线程正常，触发器" + customTaskTrigger.getName() + "触发任务结束");
                }
                siteMemory.saveOneCustomTaskTrigger(customTaskTrigger);
                customTaskTriggerRepository.save(customTaskTrigger);
            }
        }
    }

    /**
     * 自定义触发器
     *
     * @param customTaskTrigger
     * @param siteId
     */
    private void triggerFastApiModel(CustomTaskTrigger customTaskTrigger, Integer siteId) {
        CommonSiteMemory siteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        Long lastSendTime = customTaskTrigger.getLastSendTime();
        long currentTime = System.currentTimeMillis();
        if ("start".equals(customTaskTrigger.getStatus())) {
            if (customTaskTrigger.getTimeInterval() == null) {
                return;
            }
            Double timeInterval = customTaskTrigger.getTimeInterval() * 1000;
            if (lastSendTime == null || currentTime - lastSendTime >= timeInterval) {
                if (lastSendTime != null) {
                    rmsLogService.debug(siteId, "触发器[{}]触发任务间隔[{}]", customTaskTrigger.getName(), currentTime - lastSendTime);
                }
                Integer finishedCount = customTaskTrigger.getFinishedCount();
                Integer roundTaskCount = customTaskTrigger.getRoundTaskCount();
                Long endTime = null;
                if (customTaskTrigger.getEndTime() != null) {
                    ZoneId zoneId = ZoneId.systemDefault();
                    endTime = Date.from(customTaskTrigger.getEndTime().atZone(zoneId).toInstant()).getTime();
                }
                if ((customTaskTrigger.getTotalCount() == null || finishedCount < customTaskTrigger.getTotalCount()) && (endTime == null || currentTime <= endTime)) {
                    List<String> apiId = customTaskTrigger.getCodes(); //快捷接口
                    List<DataApi> allApi = dataApiRepository.findAllByIdIn(apiId);
                    for (DataApi dataApi : allApi) {
                        String method = dataApi.getMethod();
                        HttpMethod httpMethod = HttpMethod.GET;
                        if ("POST".equals(method)) {
                            httpMethod = HttpMethod.POST;
                        } else if ("GET".equals(method)) {
                            httpMethod = HttpMethod.GET;
                        }

                        String url = dataApi.getUrl();
                        HttpHeaders httpHeaders = new HttpHeaders();
                        Map<String, Object> header = dataApi.getHeader();
                        if (!CollectionUtils.isEmpty(header)) {
                            header.keySet().forEach(item -> {
                                httpHeaders.add(item, header.get(item).toString());
                            });
                        }
                        Object token = header.get("token");
//                    if (token == null){
//                        User user = this.triggerUser.get(customTaskTrigger.getId());
//                        token = user.getAppTokenMap().get("WEB");
//                    }
                        rmsLogService.debug(siteId, "token:[{}]", token);
                        httpHeaders.add("Authorization", Bearer + token);
                        httpHeaders.add("Content-Type", "application/json");
                        httpHeaders.setContentType(MediaType.valueOf(MediaType.APPLICATION_JSON_VALUE));
                        String port = environment.getProperty("server.port");
                        InetAddress localHost = null;
                        try {
                            localHost = InetAddress.getLocalHost();
                            String hostAddress = localHost.getHostAddress();
                            rmsLogService.debug(siteId, "当前ip地址[{}]，端口[{}]", hostAddress, port);
                        } catch (UnknownHostException e) {
                            throw new RuntimeException(e);
                        }
                        if (port == null) {
                            port = this.port;
                        }
                        if (!url.contains("http")) {
                            url = "http://127.0.0.1:" + port + url;
                        }
                        if (port == null) {
                            url = "http://127.0.0.1:8000" + url;
                        }
                        Map<String, List<VariableValue>> variableValues = customTaskTrigger.getVariableValues();
                        Map<String, Object> sendComment = new HashMap<>();
                        String message = "";
                        if (!CollectionUtils.isEmpty(variableValues)) {
                            List<VariableValue> valueList = variableValues.get(apiId.get(0));
                            if (!CollectionUtils.isEmpty(valueList)) {
                                for (VariableValue variableValue : valueList) {
                                    sendComment.put(variableValue.getVariableName(), variableValue.getValue());
                                }
                            }
                            sendComment.put("siteId", siteId);
                            message = Util.GSON.toJson(sendComment);
                        } else {
                            if ("Fixed".equals(dataApi.getType())) {
                                message = dataApi.getBody();
                            }
                        }
                        HttpEntity<String> httpEntity = new HttpEntity<>(message, httpHeaders);
                        SimpleClientHttpRequestFactory simpleClientHttpRequestFactory = new SimpleClientHttpRequestFactory();
                        simpleClientHttpRequestFactory.setConnectTimeout(30 * 1000);
                        simpleClientHttpRequestFactory.setReadTimeout(30 * 1000);
                        restTemplate.setRequestFactory(simpleClientHttpRequestFactory);
                        rmsLogService.debug(siteId, "触发器尝试触发接口，url:[{}], message:[{}]", url, message);
                        restTemplate.setErrorHandler(new FacePlusThrowErrorHandler());
                        try {
                            List<HttpMessageConverter<?>> messageConverters = restTemplate.getMessageConverters();
                            for (int i = 0; i < messageConverters.size(); i++) { //设置UTF_8格式
                                HttpMessageConverter<?> httpMessageConverter = messageConverters.get(i);
                                if (httpMessageConverter.getClass().equals(StringHttpMessageConverter.class)) {
                                    messageConverters.set(i, new StringHttpMessageConverter(StandardCharsets.UTF_8));
                                }
                            }
                            ResponseEntity<BaseResult> exchange = restTemplate.exchange(url, httpMethod, httpEntity, BaseResult.class);
                            if (!siteMemory.getIsWarmUp()) {
                                finishedCount += 1;
                            }
                            customTaskTrigger.setFinishedCount(finishedCount);
                            customTaskTrigger.setLastSendTime(System.currentTimeMillis());
                            rmsLogService.debug(siteId, "触发器发送了请求，url:[{}],statusCode[{}]", url, exchange.getStatusCode());
                        } catch (Exception exception) {
                            rmsLogService.error(siteId, "触发器发触发快捷接口出错[{}]", Util.getExceptionInfo(exception));
                        }
                    }
                } else {
                    if (!siteMemory.getSimulatorStatus()) {
                        //正常结束，将触发器状态置为end
                        customTaskTrigger.setStatus("end");
                        //customTaskTrigger.setFinishedCount(0);
                        customTaskTrigger.setLastSendTime(null);
                        customTaskTrigger.setFinishTime(LocalDateTime.now());
                        rmsLogService.info(siteId, "线程正常，触发器" + customTaskTrigger.getName() + "触发任务结束");
                    }
                }
                siteMemory.saveOneCustomTaskTrigger(customTaskTrigger);
                customTaskTriggerRepository.save(customTaskTrigger);
            }
        }
    }


    /**
     * 执行自定义触发器
     *
     * @param customTaskTrigger
     * @param siteId
     */
    private void triggerCustomTriggerModel(CustomTaskTrigger customTaskTrigger, Integer siteId) {
        CommonSiteMemory siteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        Long lastSendTime = customTaskTrigger.getLastSendTime();
        long currentTime = System.currentTimeMillis();
        if ("start".equals(customTaskTrigger.getStatus())) {
            if (customTaskTrigger.getTimeInterval() == null) {
                return;
            }
            //倍速
            Integer speedValue;
            Object simulatorConfigService = SpringUtil.getBean(Constant.SIMULATOR_HANDLER + Constant.CONFIG);
            if (simulatorConfigService != null) {
                speedValue = ((SimulatorConfigService) simulatorConfigService).getSpeedValue(siteId);
            } else {
                speedValue = 1;
            }

            Double timeInterval = customTaskTrigger.getTimeInterval() * 1000;
            if (lastSendTime == null || currentTime - lastSendTime >= timeInterval) {
                if (lastSendTime != null) {
                    rmsLogService.debug(siteId, "触发器[{}]触发任务间隔[{}]", customTaskTrigger.getName(), currentTime - lastSendTime);
                }
                Integer finishedCount = customTaskTrigger.getFinishedCount();
                Integer roundTaskCount = customTaskTrigger.getRoundTaskCount();
                Long endTime = null;
                if (customTaskTrigger.getEndTime() != null) {
                    ZoneId zoneId = ZoneId.systemDefault();
                    endTime = Date.from(customTaskTrigger.getEndTime().atZone(zoneId).toInstant()).getTime();
                }
                if ((customTaskTrigger.getTotalCount() == null || finishedCount < customTaskTrigger.getTotalCount()) && (endTime == null || currentTime <= endTime)) {
                    executeCustomTrigger(customTaskTrigger, speedValue);
                } else {
                    if (!siteMemory.getSimulatorStatus()) {
                        //正常结束，将触发器状态置为end
                        customTaskTrigger.setStatus("end");
                        //customTaskTrigger.setFinishedCount(0);
                        customTaskTrigger.setLastSendTime(null);
                        customTaskTrigger.setFinishTime(LocalDateTime.now());
                        rmsLogService.debug(siteId, "线程正常，触发器" + customTaskTrigger.getName() + "触发任务结束");
                    }
                }
                siteMemory.saveOneCustomTaskTrigger(customTaskTrigger);
                customTaskTriggerRepository.save(customTaskTrigger);
            }
        }
    }

    @Synchronized
    public void executeCustomTrigger(CustomTaskTrigger customTaskTrigger, Integer speedValue) {
        List<String> codes = customTaskTrigger.getCodes();
        if (CollectionUtils.isEmpty(codes)) return;
        String triggerObjectId = codes.get(0);
        TriggerObject triggerObject = triggerObjectRepository.findById(triggerObjectId).orElse(null);
        if (triggerObject == null || StringUtils.isEmpty(triggerObject.getJsData())) return;
        SimpleBindings simpleBindings = buildSimpleBindings(customTriggerFunctionService, rmsLogService,commonSiteMemoryManager.getSiteMemory(customTaskTrigger.getSiteId()));
        NashornService nashornService = SpringUtil.getBean(NashornService.class);
        Map<String, ParamStruct> jsParams = customTaskTrigger.getCustomParams();
        String newJs = triggerObject.getJsData();
        if (CollectionUtils.isEmpty(jsParams)) {
            jsParams = triggerObject.getJsParams();
        }
        if (!CollectionUtils.isEmpty(triggerObject.getJsParams())) {
            String regex = "\\{\\{(.*?)\\}\\}";
            Pattern pattern = Pattern.compile(regex);
            Matcher matcher = pattern.matcher(newJs);
            while (matcher.find()) {
                String key = matcher.group(1);
                if (!StringUtils.isEmpty(key)) {
                    String sKey = "\"{{" + key + "}}\"";
                    ParamStruct param = jsParams.get(key);
                    if (param.getValue() != null) {
                        if (param.getType().equals("STRING")) {
                            String v = "\"" + String.valueOf(param.getValue()) + "\"";
                            newJs = newJs.replace(sKey, v);
                        } else if (param.getType().equals("LIST")) {
                            List list = (List) param.getValue();
                            String v;
                            if (list.get(0) instanceof String) {
                                v = "[";
                                for (Object o : list) {
                                    v = v + "\"" + o.toString() + "\",";
                                }
                                v = v.substring(0, v.length() - 1);
                                v += "]";
                            } else {
                                v = "\"" + String.valueOf(param.getValue()) + "\"";
                            }
                            newJs = newJs.replace(sKey, v);
                        } else {
                            if (key.contains("intval")) {
                                float f;
                                if (param.getValue() instanceof Float) {
                                    f = (float) param.getValue();
                                } else {
                                    String s = param.getValue().toString();
                                    f = Float.parseFloat(s);
                                }
                                f = f / speedValue;
                                newJs = newJs.replace(sKey, String.valueOf(f));
                            } else {
                                newJs = newJs.replace(sKey, param.getValue().toString());
                            }
//                            newJs = newJs.replace(sKey, param.getValue().toString());
                        }
                    }
                }
            }
        }
        try {
            if (newJs != null) {
                customTriggerFunctionService.siteId = customTaskTrigger.getSiteId();
                customTriggerFunctionService.triggerId = customTaskTrigger.getId();
                nashornService.runScript(newJs, simpleBindings);
            }
        } catch (Exception e) {
            rmsLogService.error(customTaskTrigger.getSiteId(), "执行自定义触发器失败，error[{}]", Util.getExceptionInfo(e));
        }
    }

    public SimpleBindings buildSimpleBindings(CustomTriggerFunctionService service, RMSLogService rmsLogService,CommonSiteMemory commonSiteMemory) {

        SimpleBindings simpleBindings = new SimpleBindings();
        simpleBindings.put("triggerService", service);
        simpleBindings.put("deviceLog", rmsLogService);
        simpleBindings.put("gson", Util.GSON);
        simpleBindings.put("siteMemory", commonSiteMemory);
        return simpleBindings;
    }


    /**
     * 保存自定义任务触发器
     *
     * @return
     */
    public List<TriggerObject> saveTriggerObject(List<TriggerObject> triggerObjects) {
        if (!CollectionUtils.isEmpty(triggerObjects)) {
            triggerObjects.forEach(x -> {
                if (StringUtils.isEmpty(x.getId())) {
                    x.setCreatedByUser(UserThreadLocalManager.getUserName());
                    x.setCreateTime(LocalDateTime.now());
                }
                x.setUpdatedByUser(UserThreadLocalManager.getUserName());
                x.setUpdateTime(LocalDateTime.now());
            });
            return triggerObjectRepository.saveAll(triggerObjects);
        }
        //保存数据库重新把触发器任务加载到内存
//        this.loadTrigger(siteId);
        return triggerObjects;
    }

    /**
     * 获取所有触发对象
     *
     * @return
     */
    public List<TriggerObject> getAllTriggerObject() {
        getDefaultTriggerObjects(triggerObjectRepository.findAll());
        return triggerObjectRepository.findAll();
    }

    public void getDefaultTriggerObjects(List<TriggerObject> list) {
        StringBuilder stringBuilder = new StringBuilder();
        try {
            ClassPathResource classPathResource = new ClassPathResource("customTriggerTemplate.json");
            InputStreamReader inputStreamReader = new InputStreamReader(classPathResource.getInputStream(), StandardCharsets.UTF_8);
            BufferedReader bufferedReader = new BufferedReader(inputStreamReader);
            String tmp;
            while ((tmp = bufferedReader.readLine()) != null) {
                stringBuilder.append(tmp);
            }
            bufferedReader.close();

            Type type = new TypeToken<List<TriggerObject>>() {
            }.getType();
            List<TriggerObject> triggerObjects = Util.GSON.fromJson(stringBuilder.toString(), type);
            if (!CollectionUtils.isEmpty(triggerObjects)) {
                for (TriggerObject triggerObject : triggerObjects) {
                    if (!CollectionUtils.isEmpty(list)) {
                        long count = list.stream().filter(x -> Objects.equals(x.getName(), triggerObject.getName())).count();
                        if (count == 0) {
                            triggerObjectRepository.save(triggerObject);
                        }
                    } else {
                        triggerObjectRepository.save(triggerObject);
                    }
                }
            }
        } catch (Exception e) {
            rmsLogService.error(null, "自定义触发器预制触发对象初始化时发生异常:{}", e.getMessage());
        }
    }

    /**
     * 根据id删除触发对象
     */
    public void deleteTriggerObject(List<String> ids) {
        for (String id : ids) {
            triggerObjectRepository.deleteById(id);
        }
        //删除了也重新加载内存
//        this.loadTrigger(siteId);
    }

}
