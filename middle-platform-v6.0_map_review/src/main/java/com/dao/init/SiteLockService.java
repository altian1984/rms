package com.dao.init;



import com.codahale.metrics.MetricFilter;
import com.dao.certificate.CertificateInfo;
import com.dao.dto.base.ResultDTO;
import com.dao.entity.action.ActionModel;
import com.dao.entity.storage.StorageType;
import com.dao.metrics.MetricsReporter;
import com.dao.metrics.MetricsRepository;
import com.dao.scene.custom.entity.*;
import com.dao.sso.entity.Site;
import com.dao.sso.repository.SiteRepository;
import com.dao.storage.StorageTypeRepository;
import com.dao.task.dto.PathTaskDTO;
import com.dao.traffic.*;
import com.dao.util.ReplaceUtil;
import com.dao.vehicle.adapter.AdapterTaskDistributeHandler;
import com.dao.vertx.VerticleAbstractHandler;
import com.dao.vertx.VerticleService;
import com.google.gson.reflect.TypeToken;
import com.mongodb.client.result.DeleteResult;
import com.dao.alert.entity.AlertCenter;
import com.dao.alert.repository.AlertCenterRepository;
import com.dao.certificate.entity.Verification;
import com.dao.certificate.service.SystemInfoService;
import com.dao.charger.repository.ChargerRepository;
import com.dao.charger.service.ChargerService;
import com.dao.charger.service.ChargingStrategyService;
import com.dao.common.AdapterInfoConstant;
import com.dao.common.ChargerStatusEnum;
import com.dao.common.exception.RMSException;
import com.dao.common.log.RMSLogService;
import com.dao.config.ActionConfigurationsEntity;
import com.dao.config.ActionConfigurationsRepository;
import com.dao.device.DeviceService;
import com.dao.entity.device.action.DeviceAction;
import com.dao.device.action.DeviceActionRepository;
import com.dao.entity.device.DeviceEntity;
import com.dao.device.entity.DeviceEntityRepository;
import com.dao.device.type.DeviceConnectionInfoRepository;
import com.dao.entity.device.connect.PLCConnectionInfo;
import com.dao.dto.adapter.charger.ChargerDiscoveryDTO;
import com.dao.dto.msg.VehicleStatusDTO;
import com.dao.entity.action.ParamType;
import com.dao.entity.adapter.AdapterType;
import com.dao.entity.charger.Charger;
import com.dao.entity.load.Load;
import com.dao.entity.load.LoadSpecification;
import com.dao.entity.load.LoadType;
import com.dao.entity.model.VehicleModel;
import com.dao.entity.path.TaskStatus;
import com.dao.entity.resource.ResourceGroup;
import com.dao.entity.storage.Storage;
import com.dao.entity.storage.StorageModel;
import com.dao.entity.vehicle.Container;
import com.dao.entity.vehicle.Vehicle;
import com.dao.entity.vehicle.VehicleInfo;
import com.dao.entity.vehicle.VehicleToolingModel;
import com.dao.entity.vehicle.VehicleType;
import com.dao.load.LoadRepository;
import com.dao.load.LoadSpecificationRepository;
import com.dao.load.LoadTypeRepository;
import com.dao.matrixMap.MatrixMapService;
import com.dao.matrixMap.dto.CachedSiteMapDTO;
import com.dao.matrixMap.entity.Cell;
import com.dao.matrixMap.entity.Layout;
import com.dao.matrixMap.entity.MatrixMap;
import com.dao.matrixMap.entity.SysCell;
import com.dao.memory.CommonSiteMemory;
import com.dao.memory.CommonSiteMemoryManager;
import com.dao.memory.GlobalMemory;
import com.dao.memory.ThreadType;
import com.dao.message.MessagePub;
import com.dao.orderpool.TaskOrder;
import com.dao.orderpool.TaskOrderService;
import com.dao.plugin.PluginProgram;
import com.dao.plugin.PluginProgramRepository;
import com.dao.resource.entity.ResourceGroupBind;
import com.dao.resource.repository.ResourceGroupBindRepository;
import com.dao.resource.repository.ResourceGroupRepository;
import com.dao.resource.service.CustomTriggerService;
import com.dao.resource.service.StorageLockService;
import com.dao.resource.service.TargetLocationLockService;
import com.dao.scene.custom.CustomTaskService;
import com.dao.sso.entity.TimeZone;
import com.dao.sso.repository.TimeZoneRepository;
import com.dao.station.StationService;
import com.dao.station.StationTask;
import com.dao.storage.StorageModelRepository;
import com.dao.storage.StorageRepository;
import com.dao.sysaction.service.SystemActionService;
import com.dao.task.*;
import com.dao.task.entity.*;
import com.dao.template.service.FormTemplateService;
import com.dao.traffic.area.entity.LArea;
import com.dao.traffic.estop.EStopService;
import com.dao.traffic.estop.entity.EStop;
import com.dao.traffic.larea.LAreaService;
import com.dao.translate.I18nService;
import com.dao.util.Constant;
import com.dao.util.SpringUtil;
import com.dao.util.Util;
import com.dao.vehicle.adapter.AdapterInfoInter;
import com.dao.vehicle.dto.VehicleFindDTO;
import com.dao.vehicle.repository.VehicleToolingModelRepository;
import com.dao.vehicle.repository.VehicleTypeRepository;
import com.dao.vehicle.service.AbstractService;
import com.dao.vehicle.service.AbstractServiceImpl;
import com.dao.vehicle.service.VehicleService;
import com.dao.webhook.entity.MappingRelation;
import com.dao.webhook.entity.WebHook;
import com.dao.webhook.repository.WebHookRepository;
import com.dao.webhook.service.MessagePushDispatcher;
import com.dao.webhook.service.WebHookService;
import jdk.nashorn.internal.ir.debug.ObjectSizeCalculator;
import lombok.extern.slf4j.Slf4j;
import org.openjdk.jol.info.GraphLayout;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ClassPathResource;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.FindAndModifyOptions;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.index.Index;
import org.springframework.data.mongodb.core.index.IndexField;
import org.springframework.data.mongodb.core.index.IndexInfo;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Component;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;
import org.springframework.web.util.UriComponents;
import org.springframework.web.util.UriComponentsBuilder;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.lang.management.ManagementFactory;
import java.lang.management.MemoryMXBean;
import java.lang.management.MemoryUsage;
import java.lang.reflect.Field;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.util.*;
import com.dao.util.NullSafeConcurrentMap;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;
import java.util.stream.Collectors;


/**
 * @author wangrifeng
 * @description:
 * @date 2020/11/25
 */
@Slf4j
@Component
public class SiteLockService {

    public final static String SITE_LOCK = "SITE_LOCK";

    public static final String normalTask = "normal_task.json";

    private RMSLogService rmsLogService;

    @Autowired
    void initLog(RMSLogService rmsLogService) {
        rmsLogService.setLog(log);
        this.rmsLogService = rmsLogService;
    }

    @Value("${currentUrl}")
    private String currentUrl;

    @Autowired
    private MessagePub messagePub;

    @Autowired
    private MatrixMapService mapService;

    @Autowired
    private CommonSiteMemoryManager commonSiteMemoryManager;

    @Autowired
    private TargetLocationLockService targetLocationLockService;

    @Autowired
    private StorageLockService storageLockService;

    @Autowired
    private FormTemplateService formTemplateService;

    @Autowired
    private I18nService i18nService;

    public static SendChangeThread sendMixVehicleChangeThread;

    @Autowired
    private EStopService eStopService;

    @Autowired
    private LAreaService lAreaService;

    @Autowired
    private TrafficThreadManager trafficThreadManager;

    @Autowired
    private TaskManager taskManager;

    @Autowired
    private VehicleService vehicleService;

    @Autowired
    private DeviceEntityRepository deviceEntityRepository;

    @Autowired
    private DeviceActionRepository deviceActionRepository;

    @Autowired
    private ActionConfigurationsRepository actionConfigurationsRepository;

    @Autowired
    private ChargingStrategyService chargingStrategyService;

    @Autowired
    private LoadRepository loadRepository;

    @Autowired
    private StorageRepository storageRepository;

    @Autowired
    private StorageModelRepository storageModelRepository;

    @Autowired
    private StorageTypeRepository storageTypeRepository;

    @Autowired
    private LoadSpecificationRepository loadSpecificationRepository;

    @Autowired
    private TaskLimiterRepository taskLimiterRepository;

    @Autowired
    private SystemInfoService systemInfoService;

    @Autowired
    private CustomTaskService customTaskService;

    @Autowired
    private WebHookService webHookService;

    @Autowired
    private WebHookRepository webHookRepository;

    @Autowired
    private ResourceGroupBindRepository resourceGroupBindRepository;

    @Autowired
    private TaskRepository taskRepository;

    @Autowired
    private AlertCenterRepository alertCenterRepository;

    @Autowired
    private ChargerRepository chargerRepository;

    @Autowired
    private ChargerService chargerService;

    @Autowired
    private CustomTriggerService customTriggerService;

    @Autowired
    private TrafficLockService trafficLockService;

    @Autowired
    private TimeZoneRepository timeZoneRepository;

    @Autowired
    private ResourceGroupRepository resourceGroupRepository;

    @Autowired
    private TrafficTaskService trafficTaskService;

    @Autowired
    private StationService stationService;

    @Autowired
    private TaskOrderService taskOrderService;

    @Autowired
    private DeviceConnectionInfoRepository deviceConnectionInfoRepository;

    @Autowired
    private DeviceService deviceService;

    @Autowired
    private SystemActionService systemActionService;

    @Autowired
    private PluginProgramRepository pluginProgramRepository;

    @Autowired
    private TaskDataHistoryRepository taskDataHistoryRepository;

    @Autowired
    private TaskBuildService taskBuildService;

    @Autowired
    private MongoTemplate mongoTemplate;

    @Autowired
    private LoadTypeRepository loadTypeRepository;

    @Autowired
    private VehicleToolingModelRepository vehicleToolingModelRepository;

    @Autowired
    private VehicleTypeRepository vehicleTypeRepository;

    @Autowired
    private MessagePushDispatcher messagePushDispatcher;

    @Autowired
    private VerticleService verticleService;
    @Autowired
    private AdapterTaskDistributeHandler adapterTaskDistributeHandler;

    @Autowired
    private DaoLockDetailRepository daoLockDetailRepository;

    @Autowired
    private TaskStrategyService taskStrategyService;

    @Autowired
    private TrafficStrategyService trafficStrategyService;

    @Autowired
    private TaskService taskService;

    @Autowired
    private SiteRepository siteRepository;

    @Autowired
    private MetricsRepository metricsRepository;

    /**
     * 锁定成功后开始运行
     */
    private void lockSuccessInit(Set<Integer> siteIds) {

        mapService.getAllActiveMap();

        initVehicleAction();

        initAdapter();

        //恢复插件的内存
        initPluginMemory();

        //初始化插件翻译
        initPluginTranslation();

        //初始化本地i18n翻译文件
        this.i18nTranslationInit();

        //通知各个wcs抢锁成功
        //wcsInformService.startExecuteTask(null);


        //系统参数初始化
        formTemplateService.initTemplate("All", Constant.TEMPLATE_FILE_NAME);


        /**
         * 发送路由信息改变的mq消息
         */
        this.sendMixVehicleChange();

        initEStop();

        //恢复内存
        allCommonSiteMemoryInit(siteIds);


        //充电参数初始化数据
        chargingStrategyInit(siteIds);

        GlobalMemory.adapterConnect = true;
    }

    /**
     * 锁定失败后开始执行
     */
    private void lockFailInit() {
        //trafficManagerInitiator.stopTaskLoop();
    }

    /**
     * 启动抢锁锁线程
     *
     *
     */
    public void startSiteLock() {
        Map<String, TaskBaseStrategyValue> taskBaseStrategyValueMap = SpringUtil.getApplicationContext().getBeansOfType(TaskBaseStrategyValue.class);

        System.out.println();
        Thread thread = new Thread(() -> {
            boolean lockSuccess = false;
            int count = 0;
            while (true) {
                try {
                    this.clientTimezoneIdInit();
                    //初始化获取硬件信息并保存数据库
                    Verification verification = commonSiteMemoryManager.getVerification();
                    if (verification == null){
                        systemInfoService.initSystemHardwareInfo();
                        verification = commonSiteMemoryManager.getVerification();
                    }
                    //注册版本号
                    if(!commonSiteMemoryManager.getVersion().containsKey(Util.Dao)){
                        String path = this.getClass().getProtectionDomain().getCodeSource().getLocation().getPath();
                        commonSiteMemoryManager.initAppVersion(Util.Dao, path);
                    }
                    lockSuccess = tryLock(verification);
                    rmsLogService.debug(null,"进程抢锁线程运行中,抢锁结束,抢锁结果为:{}", lockSuccess);
                    //serverInfoService.saveServerInfo(lockSuccess,null,null);
                    boolean isSiteLock = commonSiteMemoryManager.isSystemLock();
                    if (lockSuccess) {
                        Set<Integer> siteIds = siteRepository.findAll().stream().filter(site -> site.getDisabled() == null || !site.getDisabled()).map(Site::getSiteId).collect(Collectors.toSet());
                        for(Integer siteId : commonSiteMemoryManager.getSiteIds()){
                            //检测需要关闭的内存
                            if(!siteIds.contains(siteId)){
                                commonSiteMemoryManager.removeSiteMemory(siteId);
                                verticleService.removeVerticle(siteId);
                            }
                        }

                        if (!isSiteLock) {
                            try {
                                this.lockSuccessInit(siteIds);
                            } catch (Throwable exception) {
                                rmsLogService.error(null,"进程抢锁成功,运行Exception: [{}]", Util.getExceptionInfo(exception));
                            }
                            rmsLogService.debug(null,"进程抢锁成功,运行完成");
                            //性能监控
                            GlobalMemory.scheduledReporter = MetricsReporter.forRegistry(GlobalMemory.metricRegistry)
                                    .convertRatesTo(TimeUnit.SECONDS)
                                    .convertDurationsTo(TimeUnit.MILLISECONDS)
                                    .filter(MetricFilter.ALL)
                                    .skipIdleMetrics(false)
                                    .build(formTemplateService,metricsRepository);

                            if(GlobalMemory.scheduledReporter == null){
                                GlobalMemory.scheduledReporter = RMSLogReporter.forRegistry(GlobalMemory.metricRegistry)
                                        .convertRatesTo(TimeUnit.SECONDS)
                                        .convertDurationsTo(TimeUnit.MILLISECONDS)
                                        .build(rmsLogService);
                            }

                            GlobalMemory.scheduledReporter.start(1,TimeUnit.SECONDS);
                            commonSiteMemoryManager.setSystemLock(true);
                        }

                        //开启线程
                        initThread(siteIds);


                        /**
                         * 开启pipeline线程
                         */
                        //taskThreadManager.checkAndStartPipelineThreadForSites();
                        /**
                         * 开启锁格线程
                         */
                        //trafficManagerInitiator.startTaskLoop();
                        //检测内存
                        MemoryMXBean memoryMXBean = ManagementFactory.getMemoryMXBean();
                        MemoryUsage heapMemoryUsage = memoryMXBean.getHeapMemoryUsage();

                        long used = heapMemoryUsage.getUsed();
                        long max = heapMemoryUsage.getMax();
                        if(used * 100 / max >= 85){
                            rmsLogService.debug(null,"java分配内存[{}]，已使用内存[{}]",max,used);
                            for(Integer siteId : commonSiteMemoryManager.getSiteIds()){
                                CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
                                Field[] fields = CommonSiteMemory.class.getDeclaredFields();
                                if(fields != null){
                                    for(Field field : fields){
                                        try {
                                            //String s = Util.GSON.toJson(o);
                                            Object o = ReplaceUtil.getObjectValue(commonSiteMemory,field.getName());
                                            long size = 0;
                                            if(o != null){
                                                size = GraphLayout.parseInstance(o).totalSize();
                                            }

                                            double resultCount = size/1024;
                                            resultCount = Math.round(resultCount * 1000) / 1000.0;
                                            if(resultCount >= 1024){
                                                resultCount = resultCount/1024;
                                                resultCount = Math.round(resultCount * 1000) / 1000.0;
                                                rmsLogService.debug(null,"site[{}]内存管理[{}]使用[{}]MB",siteId,field.getName(),resultCount);
                                            }
                                        } catch (Exception e) {
                                            rmsLogService.error(null, Util.getExceptionInfo(e));
                                        }
                                    }
                                }
                            }
                        }

                    } else {
                        commonSiteMemoryManager.setSystemLock(false);
                        this.lockFailInit();
                        rmsLogService.info(null,"进程抢锁失败,停止运行");
                    }
                    if (verification != null){
                        CertificateInfo systemInfoDTO = verification.getSystemInfoDTO();
                        if (systemInfoDTO != null && !StringUtils.isEmpty(systemInfoDTO.getUsbDevice())){
                            Boolean usbDevice = commonSiteMemoryManager.getUsbDevice();

                             if (usbDevice){
                                if (count > 10){
                                    Boolean readUsbInfo = systemInfoService.getReadUsbInfo(systemInfoDTO.getUsbDevice());
                                    commonSiteMemoryManager.setUsbDevice(readUsbInfo);
                                    count = 0;
                                }else {
                                    count ++;
                                }
                            }else {
                                Boolean readUsbInfo = systemInfoService.getReadUsbInfo(systemInfoDTO.getUsbDevice());
                                commonSiteMemoryManager.setUsbDevice(readUsbInfo);
                                if (readUsbInfo){
                                    count = 0;
                                }
                            }
                        }
                    }
                } catch (Throwable e) {
                    rmsLogService.error(null,e,"抢锁线程发生异常[{}]!",Util.getExceptionInfo(e));
                }

                try {
                    Thread.sleep(50000);
                } catch (InterruptedException e) {
                    rmsLogService.info(null,"抢锁线程休眠发生异常");
                }
            }
        });

        thread.start();
    }


    /**
     * 发送路由信息改变
     */
    private void sendMixVehicleChange() {
        if (StringUtils.isEmpty(currentUrl)) {
            rmsLogService.info(null, "未配置本服务地址,暂不发送路由信息改变mq");
            return;
        }
        if (sendMixVehicleChangeThread == null || !sendMixVehicleChangeThread.isAlive()) {
            sendMixVehicleChangeThread = SpringUtil.getBean(SendChangeThread.class);
            RouteChangeDTO mixVehicleRouteChangeDTO = new RouteChangeDTO(currentUrl, System.currentTimeMillis());
            commonSiteMemoryManager.setMixVehicleRouteChangeDTO(mixVehicleRouteChangeDTO);
            sendMixVehicleChangeThread.setName("sendMixVehicleChange");
            sendMixVehicleChangeThread.start();
        }
    }

    /**
     * 内存初始化
     */
    public void allCommonSiteMemoryInit(Set<Integer> siteIds) {
        StringBuilder stringBuilder = new StringBuilder();
        try {
            ClassPathResource classPathResource = new ClassPathResource(normalTask);
            InputStreamReader inputStreamReader = new InputStreamReader(classPathResource.getInputStream(), "UTF-8");
            BufferedReader bufferedReader = new BufferedReader(inputStreamReader);
            String tmp = null;
            while ((tmp = bufferedReader.readLine()) != null) {
                stringBuilder.append(tmp);
            }
            bufferedReader.close();
            Type type = new TypeToken<List<CustomTask>>() {
            }.getType();
            List<CustomTask> customTasks = Util.GSON.fromJson(stringBuilder.toString(), type);
            if(!CollectionUtils.isEmpty(customTasks)){
                for(CustomTask customTask : customTasks){
                    rmsLogService.info(null,"基础任务[{}]初始化",customTask.getCode());
                    GlobalMemory.customTaskMap.put(customTask.getCode(),customTask);
                }
            }
        } catch (Exception e) {
            rmsLogService.error(null,"基础任务初始化时发生异常:{}",e.getMessage());
        }

        rmsLogService.debug(null,"任务策略初始化");
        //先将其他插件加进来的策略禁用，防止多个插件的策略全都启用了
        if(!CollectionUtils.isEmpty(GlobalMemory.taskHoursStrategyMap)){
            for(TaskHoursStrategy taskHoursStrategy : GlobalMemory.taskHoursStrategyMap.values()){
                taskHoursStrategy.setDisabled(true);
            }
        }
        TaskBaseStrategyValue taskStrategyValue = new TaskBaseStrategyValue();
        taskStrategyValue.setTaskStrategyType(Constant.DEFAULT);
        TaskHoursStrategy taskHoursStrategy = new TaskHoursStrategy();
        taskHoursStrategy.setTaskBaseStrategyValue(taskStrategyValue);
        taskHoursStrategy.setName(Constant.DEFAULT);
        taskHoursStrategy.setId(Constant.DEFAULT);
        GlobalMemory.taskHoursStrategyMap.put(Constant.DEFAULT,taskHoursStrategy);

        rmsLogService.debug(null,"锁格策略初始化");
        if(!CollectionUtils.isEmpty(GlobalMemory.trafficStrategyMap)){
            for(TrafficStrategy trafficStrategy : GlobalMemory.trafficStrategyMap.values()){
                trafficStrategy.setDisabled(true);
            }
        }
        TrafficStrategy trafficStrategy = new TrafficStrategy();
        trafficStrategy.setTrafficStrategyType(Constant.DEFAULT);
        trafficStrategy.setName(Constant.DEFAULT);
        trafficStrategy.setId(Constant.DEFAULT);
        GlobalMemory.trafficStrategyMap.put(Constant.DEFAULT,trafficStrategy);


        if (CollectionUtils.isEmpty(siteIds)) {
            return;
        }

        for (Integer siteId : siteIds) {
            rmsLogService.debug(siteId,"siteId[{}] 恢复CommonSiteMemory", siteId);
            //commonSiteMemoryManager.recoverCommonSiteMemory(siteId);
            //恢复设备类型信息
            CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);

            List<CustomTask> customTasks = customTaskService.getCustomTaskBySiteId(siteId);
            if(!CollectionUtils.isEmpty(customTasks)){
                for(CustomTask customTask : customTasks){
                    commonSiteMemory.addDBCustomTask(customTask);
                }
            }

            //初始化任务策略
            taskStrategyService.refreshTaskStrategyType(siteId);

            //初始化锁格策略
            trafficStrategyService.refreshTrafficStrategyType(siteId);

            //恢复载具类型到内存
            rmsLogService.info(siteId,"开始恢复载具类型!");
            List<LoadType> loadTypeList = loadTypeRepository.findAllBySiteId(siteId);
            if(!CollectionUtils.isEmpty(loadTypeList)){
                //commonSiteMemory.setLoadSpecificationRepository(loadSpecificationRepository);
                loadTypeList.forEach(load->{
                    try {
                        commonSiteMemory.getLoadTypeMap().put(load.getCode(),load);
                    }catch (Exception e){
                        rmsLogService.error(siteId,"恢复载具类型[{}]出现异常:{}",Util.GSON.toJson(load),Util.getExceptionInfo(e));
                    }
                });
            }
            List<LoadSpecification> loadSpecifications = loadSpecificationRepository.findBySiteId(siteId);
            if(!CollectionUtils.isEmpty(loadSpecifications)){
                //commonSiteMemory.setLoadSpecificationRepository(loadSpecificationRepository);
                loadSpecifications.forEach(load->{
                    try {
                        commonSiteMemory.getLoadSpecificationMap().put(load.getCode(),load);
                    }catch (Exception e){
                        rmsLogService.error(siteId,"恢复载具规格[{}]出现异常:{}",Util.GSON.toJson(load),Util.getExceptionInfo(e));
                    }
                });
            }

            rmsLogService.info(siteId,"开始恢复车辆类型");
            try {
                List<VehicleType> vehicleTypes = vehicleTypeRepository.findBySiteId(siteId);
                for(VehicleType vehicleType : vehicleTypes){
                    commonSiteMemory.addVehicleType(vehicleType);
                }
            }catch (Exception e){
                rmsLogService.error(siteId,"恢复车辆类型异常:{}",Util.getExceptionInfo(e));
            }
            rmsLogService.info(siteId,"开始恢复车辆模版");
            try {
                List<VehicleModel> vehicleModels = vehicleService.findAllVehicleModelBySiteId(siteId);
                for(VehicleModel vehicleModel : vehicleModels){
                    commonSiteMemory.saveVehicleModel(vehicleModel);
                }
            }catch (Exception e){
                rmsLogService.error(siteId,"恢复车辆模版异常:{}",Util.getExceptionInfo(e));
            }

            rmsLogService.info(siteId,"开始恢复插件清单!");
            try {
                List<PluginProgram> pluginPrograms = pluginProgramRepository.findBySiteIdAndDisabled(siteId,false);
                for(PluginProgram pluginProgram : pluginPrograms){
                    commonSiteMemory.getPluginProgramMap().put(pluginProgram.getProgramCode(),pluginProgram);
                }
            }catch (Exception e){
                rmsLogService.error(siteId,"恢复插件清单异常:{}!",Util.getExceptionInfo(e));
            }

            //恢复充电桩
            rmsLogService.info(siteId,"开始恢复充电桩!");
            List<Charger> chargerList = chargerRepository.findAllBySiteId(siteId);
            if(!CollectionUtils.isEmpty(chargerList)){
                chargerList.forEach(item->{
                    try {
                        rmsLogService.info(siteId,"恢复充电桩[{}]",Util.GSON.toJson(item));
                        item.setOfflineStatus(true);
                        GlobalMemory.saveCharger(item);
                        //恢复通用充电桩
                        if (item.getAdapterType().equals(Constant.SIMPLE_CHARGER_ADAPTER)) {
                            ChargerDiscoveryDTO chargerDiscovery = new ChargerDiscoveryDTO();
                            chargerDiscovery.setTypeCode(Constant.SIMPLE_CHARGER_TYPE_CODE);
                            chargerDiscovery.setAdapterCode(Constant.SIMPLE_CHARGER_ADAPTER);
                            Map<String, String> parameter = new NullSafeConcurrentMap<>();
                            parameter.put(AdapterInfoConstant.KEY_ID,item.getChargerId());
                            chargerDiscovery.setParameter(parameter);
                            chargerService.addDiscovery(chargerDiscovery);
                        }
                    }catch (Exception e){
                        rmsLogService.error(siteId,"恢复充电桩[{}]出现异常:{}",Util.GSON.toJson(item),Util.getExceptionInfo(e));
                    }
                });
            }

            rmsLogService.info(siteId,"开始PLC信息!");
            List<PLCConnectionInfo> plcConnectionInfos = deviceConnectionInfoRepository.findAllBySiteId(siteId);
            if(!CollectionUtils.isEmpty(plcConnectionInfos)){
                plcConnectionInfos.forEach(item->{
                    try {
                        rmsLogService.info(siteId,"恢复PLC[{}]",Util.GSON.toJson(item));
                        String key = item.getId();
                        if(key!=null){
                            GlobalMemory.connectionMap.put(key, item);
                        }
                    }catch (Exception e){
                        rmsLogService.error(siteId,"恢复PLC[{}]出现异常:{}",Util.GSON.toJson(item),Util.getExceptionInfo(e));
                    }

                });
            }

            rmsLogService.info(siteId,"开始恢复设备类型!");
            List<DeviceEntity> deviceEntityList = deviceEntityRepository.findAllBySiteId(siteId);
            if(!CollectionUtils.isEmpty(deviceEntityList)){
                deviceEntityList.forEach(item->{
                    try {
                        rmsLogService.info(siteId,"恢复设备类型[{}]",Util.GSON.toJson(item));
                        GlobalMemory.deviceMap.put(item.getId(),item);
                        List<DeviceAction> deviceActionList = deviceActionRepository.findAllByDeviceId(item.getId());
                        if(!CollectionUtils.isEmpty(deviceActionList)){
                            GlobalMemory.deviceActions.put(item.getId(),deviceActionList);
                        }
                    }catch (Exception e){
                        rmsLogService.error(siteId,"恢复设备类型[{}]出现异常:{}",Util.GSON.toJson(item),Util.getExceptionInfo(e));
                    }

                });
            }

            //恢复设备独有的配置信息
            rmsLogService.info(siteId,"开始恢复设备配置信息!");
            List<ActionConfigurationsEntity> actionConfigurationsList = actionConfigurationsRepository.findAllBySiteId(siteId);
            if(!CollectionUtils.isEmpty(actionConfigurationsList)){
                actionConfigurationsList.forEach(item->{
                    try{
                        rmsLogService.info(siteId,"恢复设备配置信息[{}]",Util.GSON.toJson(item));
                        commonSiteMemory.saveActionConfigurations(item.getId(),item);
                    }catch (Exception e){
                        rmsLogService.error(siteId,"恢复设备配置信息[{}]出现异常:{}",Util.GSON.toJson(item),Util.getExceptionInfo(e));
                    }

                });
            }
            //恢复自定义的设备定关系
//            rmsLogService.info(siteId,"开始恢复设备动作!");
//            List<DeviceAction> deviceActionList = deviceActionRepository.findAllBySiteId(siteId);
//            if(!CollectionUtils.isEmpty(deviceActionList)){
//                try {
//                    List<DeviceAction> customDeviceActions = deviceActionList.stream().filter(DeviceAction::getIsCustomTemplate).collect(Collectors.toList());
//                    if(!CollectionUtils.isEmpty(customDeviceActions)){
//                        rmsLogService.info(siteId,"恢复设备动作[{}]",Util.GSON.toJson(customDeviceActions));
//                        String deviceTypeCode = customDeviceActions.get(0).getDeviceTypeCode();
//                        commonSiteMemoryManager.addDeviceAction(deviceTypeCode,customDeviceActions);
//                    }
//                }catch (Exception e){
//                    rmsLogService.error(siteId,"恢复设备动作[{}]出现异常:{}",Util.GSON.toJson(deviceActionList),Util.getExceptionInfo(e));
//                }
//
//            }
            rmsLogService.info(siteId,"开始恢复储位类型!");
            List<StorageType> storageTypes = storageTypeRepository.findAllBySiteId(siteId);
            if(!CollectionUtils.isEmpty(storageTypes)){
                storageTypes.forEach(storageType -> {
                    commonSiteMemory.getStorageTypeMap().put(storageType.getCode(),storageType);
                });
            }
            //恢复储位到内存
            rmsLogService.info(siteId,"开始恢复储位!");
            List<Storage> storageList = storageRepository.findAllBySiteId(siteId);
            List<StorageModel> storageModels = storageModelRepository.findAll();
            Map<String,StorageModel> storageModelMap = storageModels.stream().collect(Collectors.toMap(StorageModel::getCode,Function.identity(),(key1,key2)->key1));
            if(!CollectionUtils.isEmpty(storageList)){
                storageList.forEach(storage->{
                    try {
                        rmsLogService.info(siteId,"恢复储位[{}]",Util.GSON.toJson(storage));
                        if(storage.getStorageModel() != null){
                            StorageModel storageModel = storageModelMap.get(storage.getStorageModel());
                            if(storageModel == null){
                                rmsLogService.debug(siteId,"储位模型[{}]丢失！",storage.getStorageModel());
                            }
                            storage.setModel(storageModel);
                        }
                        if(storage.getLocationId() != null && storage.getAreaCode() == null){
                            Layout layout = mapService.getCachedActiveMapBySiteId(siteId);
                            if(layout != null){
                                SysCell sysCell = layout.getSysCellMap().get(storage.getLocationId());
                                if(sysCell != null){
                                    storage.setAreaCode(sysCell.getAreaCode());
                                    storageRepository.save(storage);
                                }
                            }
                        }
                        commonSiteMemory.saveStorage(storage);
                    }catch (Exception e){
                        rmsLogService.error(siteId,"恢复储位[{}]出现异常:{}",Util.GSON.toJson(storage),Util.getExceptionInfo(e));
                    }
                });
            }

            //恢复载具到内存
            rmsLogService.info(siteId,"开始恢复载具!");
            List<Load> loadList = loadRepository.findAllBySiteId(siteId);
            if(!CollectionUtils.isEmpty(loadList)){
                //commonSiteMemory.setLoadSpecificationRepository(loadSpecificationRepository);
                Layout layout = mapService.getCachedActiveMapBySiteId(siteId);
                loadList.forEach(load->{
                    try {
                        LoadSpecification loadSpecification = commonSiteMemory.getLoadSpecification(load.getLoadSpecificationCode());
                        rmsLogService.info(siteId,"恢复载具[{}]",Util.GSON.toJson(load));
                        recoverLoad(commonSiteMemory,load,layout);
                        messagePushDispatcher.pushLoadMessage(load);
                    }catch (Exception e){
                        rmsLogService.error(siteId,"恢复载具[{}]出现异常:{}",Util.GSON.toJson(load),Util.getExceptionInfo(e));
                    }
                });
            }

            //恢复WebHook内存
            rmsLogService.info(siteId,"开始恢复WebHook!");
            List<WebHook> allWebHook = webHookRepository.findAllBySiteId(siteId);
            List<MappingRelation> allRelation = new ArrayList<>();
            if (!CollectionUtils.isEmpty(allWebHook)){
                try {
                    commonSiteMemory.saveWebHook(allWebHook);
                    for (WebHook webHook : allWebHook){
                        List<MappingRelation> urlMappingRelation = webHook.getUrlMappingRelation();
                        if(!CollectionUtils.isEmpty(urlMappingRelation)){
                            urlMappingRelation.forEach(mappingRelation -> mappingRelation.setId(webHook.getId()));
                            allRelation.addAll(webHook.getUrlMappingRelation());
                        }
                    }
                    webHookService.saveRegisterTopic(allRelation,commonSiteMemory, siteId);
                }catch (Exception e){
                    rmsLogService.error(siteId,"恢复WebHook出现异常:{}",Util.getExceptionInfo(e));
                }
            }

            //恢复组绑定关系到内存
            rmsLogService.info(siteId,"开始恢复资源组及其绑定关系!");
            try {
                List<ResourceGroupBind> allResourceBind = resourceGroupBindRepository.findAllBySiteId(siteId);
                if (!CollectionUtils.isEmpty(allResourceBind)){
                    commonSiteMemory.updateResourceBindMap(siteId, allResourceBind);
                }
                List<ResourceGroup> allResourceGroup = resourceGroupRepository.findAllBySiteId(siteId);
                if (!CollectionUtils.isEmpty(allResourceGroup)){
                    for(ResourceGroup resourceGroup : allResourceGroup){
                        commonSiteMemory.saveResourceGroupMap(resourceGroup);
                    }
                }
            }catch (Exception e){
                rmsLogService.error(siteId,"恢复资源组及其绑定关系出现异常:{}",Util.getExceptionInfo(e));
            }

            //恢复工装模型
            rmsLogService.info(siteId,"开始恢复工装模型!");
            try {
                List<VehicleToolingModel> vehicleToolingModels = vehicleToolingModelRepository.findAllBySiteId(siteId);
                for (VehicleToolingModel vehicleToolingModel : vehicleToolingModels) {
                    commonSiteMemory.getVehicleToolingModelMap().put(vehicleToolingModel.getId(), vehicleToolingModel);
                }
            }catch (Exception e){
                rmsLogService.error(siteId,"恢复恢复工装模型出现异常:{}",Util.getExceptionInfo(e));
            }

            //恢复车型
            rmsLogService.info(siteId, "开始恢复车型!");
            try {
                List<VehicleType> vehicleTypes = vehicleTypeRepository.findBySiteId(siteId);
                for (VehicleType vehicleType : vehicleTypes) {
                    commonSiteMemory.addVehicleType(vehicleType);
                }
            } catch (Exception e) {
                rmsLogService.error(siteId, "恢复恢复车型出现异常:{}", Util.getExceptionInfo(e));
            }

            //模拟小车内存初始化
            rmsLogService.info(siteId,"开始恢复模拟车信息!");
            List<Vehicle> vehicles = vehicleService.findVehicleBySiteId(siteId);
            List<VehicleInfo> vehicleInfos = vehicleService.getVehicleInfoBySiteId(siteId);
            Map<String,VehicleInfo> vehicleInfoMap = vehicleInfos.stream().collect(Collectors.toMap(VehicleInfo::getId, Function.identity(),(key1, key2)->key2));
            Map<String,Vehicle> vehicleMap = vehicles.stream().collect(Collectors.toMap(Vehicle::getId, Function.identity(),(key1, key2)->key2));
            List<VehicleFindDTO> vehicleFindDTOS = new ArrayList<>();
            for(Vehicle vehicle : vehicles){
                try {
                    if(vehicle.getId() == null){
                        continue;
                    }
                    VehicleInfo vehicleInfo = vehicleInfoMap.get(vehicle.getId());
                    if(vehicleInfo == null){
                        continue;
                    }
                    rmsLogService.info(siteId,"恢复车辆信息[{}]",Util.GSON.toJson(vehicleInfo));
                    VehicleModel vehicleModel = commonSiteMemory.getVehicleModel(vehicle.getVehicleModel());
                    if(vehicleModel != null){
                        rmsLogService.debug(siteId,"当前小车[{}]已注册!小车绑定类型[{}]!",vehicle.getVehicleCode(),vehicle.getVehicleType());
                        //vehicleStatusService.goIntoVehicleStatusIdle(siteId,vehicleCode,true);
                        //vehicleLoginMaintain(siteId,vehicleCode);
                        try {
                            trafficLockService.vehicleLogin(vehicleInfo,vehicleModel);
                        } catch (Exception e) {
                            rmsLogService.error(siteId,"小车[{}]恢复内存(恢复锁格)失败:{}",vehicle.getId(),Util.getExceptionInfo(e));
                        }
                        targetLocationLockService.forceLockTargetCellUsingVehicle(vehicleInfo.getCurrentLocationId(),vehicleInfo);
                        targetLocationLockService.unlockTargetCellPerVehicle(vehicleInfo);
                        vehicleInfo.setActionProgressMap(null);
                        commonSiteMemory.getVehicleInfoMap().put(vehicleInfo.getId(),vehicleInfo);
                        if(vehicleInfo.getAdditional() != null && vehicleInfo.getAdditional().get("leaveLoad") != null){
                            ResourceLeave resourceLeave = Util.GSON.fromJson(Util.GSON.toJson(vehicleInfo.getAdditional().get("leaveLoad")),ResourceLeave.class);
                            commonSiteMemory.getNeedLeaveLoad().put(vehicleInfo.getId(),resourceLeave);
                        }
                    }else{
                        rmsLogService.debug(siteId,"当前小车[{}]已注册!但未找到绑定的类型[{}],小车需要重新注册!",vehicle.getVehicleCode(),vehicle.getVehicleType());
                            /*vehicle.setRegister(false);
                            vehicle.setDisabled(true);*/
                    }
                    if (null == vehicle.getFindType() && null != vehicleModel.getAdapterType() && "KC_LATENT_ADAPTER".equalsIgnoreCase(vehicleModel.getAdapterType())) {
                        vehicle.setFindType("single");
//                        Map<String,String> findParams = new HashMap<>();
//                        if (null != vehicle.getBaseInfo() && null != vehicle.getBaseInfo().getOtherInfo()) {
//                            findParams.put("ip", vehicle.getBaseInfo().getOtherInfo().get("ip"));
//                        }
//                        findParams.put("port", "502");
//                        vehicle.setFindParams(findParams);
                    }
                    if((vehicle.getIsSimulator() != null && vehicle.getIsSimulator()) || vehicle.getFindType() != null){
                        VehicleStatusDTO vehicleStatusDTO = new VehicleStatusDTO();
                        vehicleStatusDTO.setSiteId(vehicle.getSiteId());
                        vehicleStatusDTO.setVehicleModel(vehicle.getVehicleModel());
                        vehicleStatusDTO.setBattery(vehicleInfo.getBattery());
                        vehicleStatusDTO.setBatteryVoltage(vehicleInfo.getBatteryVoltage());
                        vehicleStatusDTO.setBatteryTemperature(vehicleInfo.getBatteryTemperature());
                        vehicleStatusDTO.setCurrentNaviId(vehicleInfo.getCurrentNaviId());
                        vehicleStatusDTO.setLocationId(vehicleInfo.getCurrentLocationId());
                        vehicleStatusDTO.setNAngle(vehicleInfo.getNaviDirection());
                        vehicleStatusDTO.setAngle(vehicleInfo.getDirection());
                        vehicleStatusDTO.setContainers(vehicleInfo.getContainers());
                        vehicleStatusDTO.setBaseInfo(vehicle.getBaseInfo());
                        vehicleStatusDTO.setBrand(vehicle.getBrand());
                        vehicleStatusDTO.setIsSimulator(vehicle.getIsSimulator());
                        vehicleStatusDTO.setX(vehicleInfo.getX());
                        vehicleStatusDTO.setY(vehicleInfo.getY());
                        vehicleStatusDTO.setVehicleType(vehicle.getVehicleType());
                        vehicleStatusDTO.setVehicleModel(vehicle.getVehicleModel());
                        vehicleStatusDTO.setAdapterType(vehicleModel.getAdapterType());
                        vehicleStatusDTO.setVehicleCode(vehicle.getVehicleCode());
                        vehicleStatusDTO.setAreaCode(vehicleInfo.getAreaCode());
                        vehicleStatusDTO.setMapId(vehicleInfo.getCurrentMapId());
                        VehicleFindDTO vehicleFindDTO = new VehicleFindDTO();
                        vehicleFindDTO.setSiteId(vehicle.getSiteId());
                        vehicleFindDTO.setVehicleAdapter(vehicleModel.getAdapterType());
                        vehicleFindDTO.setIsSimulator(vehicle.getIsSimulator());
                        vehicleFindDTO.setVehicleStatusDTO(vehicleStatusDTO);
                        vehicleFindDTO.setType(vehicle.getFindType());
                        vehicleFindDTO.setParams(vehicle.getFindParams());
                        vehicleFindDTOS.add(vehicleFindDTO);
                    }
                }catch (Exception e){
                    rmsLogService.error(siteId,"小车[{}]恢复内存失败:{}",vehicle.getId(),Util.getExceptionInfo(e));
                }
            }

            //恢复限流器
            List<TaskLimiter> taskLimiters = taskLimiterRepository.findBySiteId(siteId);
            if(!CollectionUtils.isEmpty(taskLimiters)){
                for(TaskLimiter taskLimiter : taskLimiters){
                    if(taskLimiter.getLimitType() != null && taskLimiter.getTaskLimitTime() != null){
                        commonSiteMemory.saveTaskLimit(taskLimiter);
                    }
                }
            }


            //任务内存恢复
            //执行中任务恢复
            List<VehicleTask> tasks = taskRepository.findAllBySiteId(siteId);
            Map<String,VehicleTask> executeTasks = new NullSafeConcurrentMap<>();
            Map<String,VehicleTask> pipelineTasks = new NullSafeConcurrentMap<>();
            if(!CollectionUtils.isEmpty(tasks)){
                //按照更新时间排序
                try {
                    tasks = tasks.stream().sorted((task1,task2)->{
                        if(task1.getUpdateTime() == null && task2.getUpdateTime() == null){
                            return 0;
                        }
                        if(task1.getUpdateTime() == null){
                            return 1;
                        }
                        if(task2.getUpdateTime() == null){
                            return -1;
                        }
                        long compareTo = task1.getUpdateTime().compareTo(task2.getUpdateTime());
                        if(compareTo > 0){
                            return -1;
                        }else if(compareTo < 0){
                            return 1;
                        }else{
                            return 0;
                        }
                    }).collect(Collectors.toList());
                }catch (Exception e){
                    rmsLogService.error(siteId,"恢复任务时排序出现异常:{}",Util.getExceptionInfo(e));
                }

                List<String> workVehicle = new ArrayList<>();
                Layout layout = mapService.getCachedActiveMapBySiteId(siteId);
                for(VehicleTask task : tasks){
                    try {
                        String customCode = task.getCustomCode();
                        String currentVehicleCode = task.getCurrentVehicleCode();
                        String vehicleModel = task.getVehicleModel();
                        String taskId = task.getTaskId();
                        VehicleInfo vehicleInfo = null;
                        Vehicle vehicle = null;
                        VehicleModel model = null;
                        if(TaskStatus.Wait.equals(task.getTaskStatus()) || TaskStatus.Executing.equals(task.getTaskStatus())){
                            if(currentVehicleCode == null || vehicleModel == null){
                                //todo 执行的任务小车丢失了，特殊处理
                                rmsLogService.debug(siteId,"无法恢复任务[{}]，任务当前没有使用的小车!",taskId);
                                continue;
                            }
                            vehicleInfo = vehicleInfoMap.get(Util.createId(siteId,vehicleModel,currentVehicleCode));
                            vehicle = vehicleMap.get(Util.createId(siteId,vehicleModel,currentVehicleCode));
                            model = commonSiteMemory.getVehicleModel(vehicleModel);
                            if(vehicle == null || model == null || vehicleInfo == null){
                                //todo 小车不存在了
                                rmsLogService.debug(siteId,"无法恢复任务[{}]，任务当前使用的小车[{}]不存在!",taskId,currentVehicleCode);
                                continue;
                            }
                        }
                        //看下历史记录里面有没有记录
                        Optional<VehicleTaskDataHistory> vehicleTaskHistory = taskDataHistoryRepository.findById(taskId);
                        if(vehicleTaskHistory.isPresent()){
                            rmsLogService.debug(siteId,"无法恢复任务[{}]，任务已完成!",taskId);
                            taskService.saveTaskHistory(task);
                            taskRepository.deleteById(taskId);
                            continue;
                        }
                        if(TaskStatus.Cancelling.equals(task.getTaskStatus())){
                            //任务正在取消中
                            //看下任务有路径没
                        }
                        if(customCode == null){
                            //todo 执行的任务没有自定义任务，特殊处理
                            rmsLogService.debug(siteId,"无法恢复任务[{}]，任务当前无使用的自定义任务!",taskId);
                            continue;
                        }
                        CustomTask customTask = customTaskService.getCustomTaskByCustomCode(siteId,customCode);
                        if(customTask == null){
                            customTask = GlobalMemory.customTaskMap.get(customCode);
                        }
                        if(customTask == null){
                            //todo 执行的任务的自定义任务丢失了，特殊处理
                            rmsLogService.debug(siteId,"无法恢复任务[{}]，任务当前使用的自定义任务[{}]丢失!",taskId,customCode);
                            continue;
                        }

                        String clone = Util.GSON.toJson(customTask);

                        CustomTask executeCustomTask = Util.GSON.fromJson(clone,CustomTask.class);
                        executeCustomTask.initActionCodes();
                        //executeCustomTask = customTaskService.getAppointResourceCustomTask(task.getCustomTaskDTO(),executeCustomTask,commonSiteMemory);

                        if(TaskStatus.New.equals(task.getTaskStatus())){
                            commonSiteMemory.addVehicleCustomTask(taskId,executeCustomTask);
                            commonSiteMemory.recordPipelineTaskParams(commonSiteMemory.recordTaskParamsCount(task,executeCustomTask,false),taskId);
                            pipelineTasks.put(taskId,task);
                        }else{
                            if(TaskStatus.Cancelling.equals(task.getTaskStatus())){
                                commonSiteMemory.taskCancel(taskId,task.getCancelForce());
                            }
                            String vehicleUniqueId = Util.createId(siteId,vehicleModel,currentVehicleCode);
                            //当前小车没有任务恢复回来则恢复当前任务
                            if(!workVehicle.contains(vehicleUniqueId)){
                                Integer currentStepId = task.getCurrentStepId();
                                if(currentStepId == null){
                                    currentStepId = 0;
                                }
                                if(currentStepId != null && currentStepId >= executeCustomTask.getActionCodes().size()){
                                    //当前步骤已经超出自定义任务节点数量
                                    //直接finish
                                    task.setTaskStatus(TaskStatus.Finished);
                                    taskService.saveTaskHistory(task);
                                    taskRepository.deleteById(task.getTaskId());
                                    continue;
                                }
                                //开始锁小车，载具资源
                                commonSiteMemory.lockVehicle(currentVehicleCode,vehicleModel,taskId);
                                rmsLogService.trace(siteId, "强制加锁vehicle,vehicleCode:{},taskId:{}", currentVehicleCode, taskId);
                                if(task.getChargerCode() != null){
                                    boolean flag = commonSiteMemory.lockCharger(taskId,task.getChargerId(),task.getChargerCode(),task.getCurrentVehicleCode(),task.getVehicleModel());
                                    rmsLogService.info(siteId, "锁充电桩:{},vehicleCode:{},[{}]", task.getChargerId(), task.getCurrentVehicleCode(),flag);
                                    chargerService.updateChargerStatus(task.getChargerCode(), ChargerStatusEnum.ASSIGNED);
                                }
                                List<String> loads = task.getLoads();
                                if(!CollectionUtils.isEmpty(loads)){
                                    //小车身上的载具需要拿回来
                                    //小车当时可能把载具丢了，但是后面任务节点需要载具
                                    if(vehicleInfo != null){
                                        List<Container> containers = vehicleInfo.getContainers();
                                        if(!CollectionUtils.isEmpty(containers)){
                                            for(Container container : containers){
                                                if(Util.checkLoadIsTrue(container.getLoadUniqueId())){
                                                    commonSiteMemory.lockLoad(taskId,container.getLoadUniqueId());
                                                }
                                            }
                                        }
                                    }
                                    //查看当前节点以及后面节点
                                    Map<String, CustomAction> customActionMap = executeCustomTask.getCustomActions();
                                    Map<String, CustomWaitAction> customWaitActionMap = executeCustomTask.getCustomWaits();
                                    for(int i = currentStepId;i < executeCustomTask.getActionCodes().size();i++){
                                        String actionCode = executeCustomTask.getActionCodes().get(i);
                                        CustomAction customAction = null;
                                        CustomWaitAction customWaitAction = null;
                                        if(customActionMap != null){
                                            customAction = customActionMap.get(actionCode);
                                        }
                                        if(customWaitActionMap != null){
                                            customWaitAction = customWaitActionMap.get(actionCode);
                                        }
                                        String paramKey = null;
                                        if(customAction != null){
                                            paramKey = customAction.getStep();
                                        }else if(customWaitAction != null){
                                            paramKey = customWaitAction.getStep();
                                        }
                                        String stepResourceType= Constant.stepTargetResourceType+"-"+paramKey;
                                        String stepResource = Constant.stepTargetResource+"-"+paramKey;
                                        String type = String.valueOf(task.getActualTarget().get(stepResourceType));
                                        String resource = String.valueOf(task.getActualTarget().get(stepResource));
                                        if(type != null && resource != null){
                                            //当前节点正好就是载具
                                            if(type.equals(ParamType.LOAD.toString())){
                                                commonSiteMemory.lockLoad(taskId,resource);
                                            }else{
                                                //看当前节点是否有前置任务
                                                if(customAction != null){
                                                    List<CustomCheckParam> customCheckParams = customAction.getCheckParams();
                                                    if(!CollectionUtils.isEmpty(customCheckParams)){
                                                        for(CustomCheckParam customCheckParam : customCheckParams){
                                                            if(customCheckParam.getActionCode() != null){
                                                                Map<String,Object> actualTarget = task.getActualTarget();
                                                                if(actualTarget != null){
                                                                    //清除前置任务的目标
                                                                    actualTarget.remove(customCheckParam.getActionCode()+"-"+paramKey+"_location");
                                                                    task.setActualTarget(actualTarget);
                                                                }
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                Map<String,CustomAction> customActionMap = executeCustomTask.getCustomActions();
                                Map<String, CustomWaitAction> customWaitActionMap = executeCustomTask.getCustomWaits();
                                if(customActionMap != null || customWaitActionMap != null){
                                    Map<String,List<String>> actionStoreCellIds = task.getStoreCellIds();
                                    Map<String,List<String>> actionRelyStorages = task.getRelyStorages();
                                    for(int i = 0;i < executeCustomTask.getActionCodes().size();i++){
                                        String actionCode = executeCustomTask.getActionCodes().get(i);
                                        CustomAction customAction = null;
                                        CustomWaitAction customWaitAction = null;
                                        if(customActionMap != null){
                                            customAction = customActionMap.get(actionCode);
                                        }
                                        if(customWaitActionMap != null){
                                            customWaitAction = customWaitActionMap.get(actionCode);
                                        }
                                        if(customAction == null && customWaitAction == null){
                                            continue;
                                        }
                                        boolean lockTarget = false;
                                        boolean lockStorage = false;

                                        if(currentStepId > i){
                                            //看下当前节点是否要求任务结束才解锁相关的内容
                                            Map<String,LockTime> resourceTime = null;
                                            if(customAction != null){
                                                resourceTime = customAction.getReleaseResourceTime();
                                            }
                                            if(resourceTime != null && resourceTime.get(Constant.STORE) != null){
                                                LockTime storageUnLock = resourceTime.get(Constant.STORE);
                                                if(LockTime.AfterTaskEnd.equals(storageUnLock)){
                                                    lockStorage = true;
                                                }
                                            }
                                            if(resourceTime != null && resourceTime.get(Constant.TARGET) != null){
                                                LockTime storageUnLock = resourceTime.get(Constant.TARGET);
                                                if(LockTime.AfterTaskEnd.equals(storageUnLock)){
                                                    lockStorage = true;
                                                }
                                            }
                                        }else{
                                            lockTarget = true;
                                            lockStorage = true;
                                            //锁区域
                                            String paramKey = null;
                                            if(customAction != null){
                                                paramKey = customAction.getStep();
                                            }else if(customWaitAction != null){
                                                paramKey = customWaitAction.getStep();
                                            }
                                            String key = Constant.stepTargetLocation+"-"+paramKey;
                                            if(task.getActualTarget() != null){
                                                Object o = task.getActualTarget().get(key);
                                                if(o instanceof String){
                                                    String targetCellId = String.valueOf(o);
                                                    commonSiteMemory.lockCellAreaTask(targetCellId,taskId,vehicleInfo);
                                                }
                                            }
                                        }
                                        //锁目标点
                                        if(lockTarget){
                                            Map<String,List<String>> actionTargetCellIds = task.getTargetLocationIds();
                                            if(!CollectionUtils.isEmpty(actionTargetCellIds)){
                                                List<String> targetLocationIds = actionTargetCellIds.get(actionCode);
                                                if(!CollectionUtils.isEmpty(targetLocationIds)){
                                                    for(String locationId : targetLocationIds){
                                                        SysCell sysCell = layout.getSysCellMap().get(locationId);
                                                        MatrixMap matrixMap = mapService.getVehicleLocationMap(model,sysCell);
                                                        Cell cell = null;
                                                        if(sysCell != null && sysCell.getCellMap() != null && matrixMap != null){
                                                            cell = sysCell.getCellMap().get(matrixMap.getId());
                                                        }
                                                        Integer targetAngle = taskBuildService.getAdapterTaskBuild(model.getAdapterType(vehicle)).getTargetLocationVehicleAngle(locationId,matrixMap,commonSiteMemory);
                                                        targetLocationLockService.lockTargetCellUsingTask(cell, taskId, targetAngle, vehicleInfo);
                                                    }
                                                }
                                            }
                                        }
                                        List<String> allStorages = new ArrayList<>();
                                        if(actionRelyStorages != null && actionRelyStorages.get(actionCode) != null){
                                            allStorages.addAll(actionRelyStorages.get(actionCode));
                                        }
                                        if(lockStorage){
                                            if(actionStoreCellIds != null && actionStoreCellIds.get(actionCode) != null){
                                                allStorages.addAll(actionStoreCellIds.get(actionCode));
                                            }
                                        }
                                        if(!CollectionUtils.isEmpty(allStorages)){
                                            List<String> loadCodes = task.getLoads();
                                            String loadCode = null;
                                            LoadSpecification loadModel = null;
                                            Integer loadAngle = null;
                                            if(!CollectionUtils.isEmpty(loadCodes)){
                                                for(String code : loadCodes){
                                                    String loadId = Util.createId(siteId,task.getLoadType(),loadCodes.get(0));
                                                    Load load = commonSiteMemory.getLoadById(loadId);
                                                    if(load != null){
                                                        loadModel = commonSiteMemory.getLoadSpecification(load.getLoadSpecificationCode());
                                                        if(loadModel != null){
                                                            loadCode = load.getLoadCode();
                                                            loadAngle = load.getAngle();
                                                            break;
                                                        }
                                                    }
                                                }
                                            }else if(customAction != null){
                                                loadCode = taskId;
                                                loadModel = commonSiteMemory.getLoadSpecification(customAction.getLoadModelCode());
                                                loadAngle = 0;
                                            }
                                            for(String storeCode : allStorages){
                                                Storage storage = commonSiteMemory.getStorageById(storeCode);
                                                String locationId = null;
                                                SysCell sysCel = null;
                                                if(storage == null || ParamType.GROUND.toString().equals(storage.getStorageType())){
                                                    int index = storeCode.indexOf(ParamType.GROUND.toString());
                                                    locationId = storeCode.substring(1+index+ParamType.GROUND.toString().length());
                                                    sysCel = layout.getSysCellMap().get(locationId);
                                                }else{
                                                    locationId = storage.getLocationId();
                                                    sysCel = layout.getSysCellMap().get(locationId);
                                                }
                                                storageLockService.canLockStorageForTask(siteId,storeCode,sysCel, taskId,loadCode,loadModel,loadAngle);
                                            }
                                        }
                                    }
                                }
                                //将任务需要的内容放入自定义任务内
                                //加入执行对列
                                workVehicle.add(vehicleUniqueId);
                                commonSiteMemory.addVehicleCustomTask(taskId,executeCustomTask);
                                if(task.getVehicleStepTasks() == null || currentStepId >= task.getVehicleStepTasks().size()){
                                    //当前步骤超出计算出来的子任务数量
                                    //任务需要转入pipeline
                                    commonSiteMemory.recordPipelineTaskParams(commonSiteMemory.recordTaskParamsCount(task,executeCustomTask,false),taskId);
                                    pipelineTasks.put(taskId,task);
                                    continue;
                                }else if(task.getCurrentActionCode() != null){
                                    Map<Integer,Map<String, PathTaskDTO>> pathActions = task.getVehicleStepTasks();
                                    if(!CollectionUtils.isEmpty(pathActions)){
                                        Map<String,PathTaskDTO> pathActionTaskMap = pathActions.get(currentStepId);
                                        if(!CollectionUtils.isEmpty(pathActionTaskMap)){
                                            PathTaskDTO pathActionTask = pathActionTaskMap.get(task.getCurrentActionCode());

                                            if(pathActionTask != null){
                                                pathActionTask.setTaskStatus(TaskStatus.Executing);
                                                pathActionTaskMap.put(task.getCurrentActionCode(),pathActionTask);
                                                pathActions.put(currentStepId,pathActionTaskMap);
                                                task.setVehicleStepTasks(pathActions);
                                            }
                                        }

                                    }
                                }
                                //todo 恢复任务锁格
                                //task.resetPart();
                                task.setIsExecuted(true);
                                commonSiteMemory.recordExecuteTaskParams(commonSiteMemory.recordTaskParamsCount(task,executeCustomTask,true),task.getTaskId());
                                executeTasks.put(taskId,task);
                            }
                        }
                    }catch (Exception e){
                        rmsLogService.error(siteId,"恢复任务[{}]出现异常:{}",Util.GSON.toJson(task),Util.getExceptionInfo(e));
                    }
                }
            }
            //恢复站点代理
            rmsLogService.info(siteId,"开始站点代理!");
            Map<String,StationTask> stationTaskMap = new NullSafeConcurrentMap<>();
            List<StationTask> stationTasks = stationService.getStationTasks(siteId,TaskStatus.Executing);
            if(!CollectionUtils.isEmpty(stationTasks)){
                for(StationTask stationTask : stationTasks){
                    if(stationTask.getArriveStation() != null){
                        if(stationTask.getArriveStation() == 0){
                            //到站
                            if(stationTask.getArriveTaskId() != null){
                                VehicleTask vehicleTask = executeTasks.get(stationTask.getArriveTaskId());
                                if(vehicleTask != null){
                                    commonSiteMemory.lockStationArrive(stationTask.getStationCode(),Util.createId(siteId,vehicleTask.getVehicleModel(),vehicleTask.getCurrentVehicleCode()));
                                }
                            }
                            rmsLogService.trace(siteId, "订单[{}]进站[{}]!", stationTask.getArriveTaskId(), stationTask.getStationCode());
                        }else if(stationTask.getArriveStation() == 2){
//                            Station station = MatrixMapUtil.getStationByStationCode(layout,stationTask.getStationCode());
//                            Integer maxSize = 10;
//                            if(station != null && station.getMaxVehicle() != null){
//                                maxSize = station.getMaxVehicle();
//                            }
                            //commonSiteMemory.canLockArriveStationWait(stationTask.getStationCode(),stationTask.getWaitCell(),stationTask.getOrderId(),maxSize);
                        }
                    }
                    stationTaskMap.put(stationTask.getId(),stationTask);
                }
            }
            List<StationTask> newStationTasks = stationService.getStationTasks(siteId,TaskStatus.New);
            if(!CollectionUtils.isEmpty(newStationTasks)){
                stationTaskMap.putAll(newStationTasks.stream().collect(Collectors.toMap(StationTask::getId,Function.identity(),(k1,k2)->k1)));
            }

            List<StationTask> cancelStationTasks = stationService.getStationTasks(siteId,TaskStatus.Cancelling);
            if(!CollectionUtils.isEmpty(cancelStationTasks)){
                for(StationTask stationTask : cancelStationTasks){
                    commonSiteMemory.cancelStationTask(stationTask.getId());
                    stationTaskMap.put(stationTask.getId(),stationTask);
                }
            }

            //订单初始
            rmsLogService.info(siteId,"恢复订单!");
            List<TaskOrder> taskOrders = taskOrderService.getTaskOrdersByStatus(siteId,Arrays.asList(TaskStatus.New,TaskStatus.Prepare,TaskStatus.Executing,TaskStatus.Wait,TaskStatus.Pause));
            Map<String,TaskOrder> prepareOrder = new NullSafeConcurrentMap<>();
            Map<String,TaskOrder> executeOrder = new NullSafeConcurrentMap<>();
            Map<String,TaskOrder> submitOrder = new NullSafeConcurrentMap<>();
            for(TaskOrder taskOrder : taskOrders){
                try {
                    TaskStatus taskStatus = taskOrderService.initTaskOrder(taskOrder);
                    if(TaskStatus.New.equals(taskStatus)){
                        submitOrder.put(taskOrder.getId(),taskOrder);
                    }else if(TaskStatus.Prepare.equals(taskStatus)){
                        prepareOrder.put(taskOrder.getId(),taskOrder);
                    }else{
                        executeOrder.put(taskOrder.getId(),taskOrder);
                    }
                }catch (Exception e){
                    rmsLogService.error(siteId,Util.getExceptionInfo(e));
                }
            }
            //恢复订单，站点，任务内存
            commonSiteMemory.getExecuteTaskOrderMap().putAll(executeOrder);
            commonSiteMemory.getTaskOrderMap().putAll(prepareOrder);
            commonSiteMemory.getPrepareTaskOrderMap().putAll(submitOrder);

            commonSiteMemory.getStationTaskMap().putAll(stationTaskMap);

            commonSiteMemory.getExecuteTaskMap().putAll(executeTasks);
            commonSiteMemory.getPipelineTaskMap().putAll(pipelineTasks);

            //恢复告警信息 将未处理的告警信息置为已处理
            rmsLogService.info(siteId,"开始恢复告警信息!");
            List<AlertCenter> siteRecoverList = alertCenterRepository.getAllByIsDismissedAndSiteId(false,siteId);
            if(!CollectionUtils.isEmpty(siteRecoverList)){
//                siteRecoverList.forEach(item->{
//                    item.setIsDismissed(true);
//                    item.setDismissedTime(LocalDateTime.now());
//                    item.setDismissedUserName("system");
//                });
//                alertCenterRepository.saveAll(siteRecoverList);
                alertCenterRepository.deleteAll(siteRecoverList);
            }

            //模拟器登陆
            if(!CollectionUtils.isEmpty(vehicleFindDTOS)){
                for(VehicleFindDTO vehicleFindDTO : vehicleFindDTOS){
                    try {
                        vehicleService.findVehicle(vehicleFindDTO);
                    }catch (Exception e){
                        rmsLogService.error(siteId,"小车[{}]恢复内存失败:{}",vehicleFindDTO.getVehicleStatusDTO().getVehicleCode(),Util.getExceptionInfo(e));
                    }
                }
            }
        }
    }

    /**
     * 开启线程
     */
    public void initThread(Set<Integer> siteIds){
//        initDeviceMonitor(siteIds);
        for(Integer siteId : siteIds){
            try {
                rmsLogService.debug(siteId,"开始初始线程!");
                CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
                trafficThreadManager.startTaskLoop(siteId);

                if(!verticleService.hasVerticle(siteId,ThreadType.TASK_PREPARE_LOOP.toString())){
                    VerticleAbstractHandler verticleAbstractHandler = new VerticleAbstractHandler(siteId,10,()->taskManager.doPrepareLoop(siteId));
                    verticleService.addVerticle(siteId,ThreadType.TASK_PREPARE_LOOP.toString(),verticleAbstractHandler);
                }

                if(!verticleService.hasVerticle(siteId,ThreadType.TASK_EXECUTE_LOOP.toString())){
                    VerticleAbstractHandler verticleAbstractHandler = new VerticleAbstractHandler(siteId,100,()->taskManager.doExecuteLoop(siteId));
                    verticleService.addVerticle(siteId,ThreadType.TASK_EXECUTE_LOOP.toString(),verticleAbstractHandler);
                }

                if(!verticleService.hasVerticle(siteId,ThreadType.TASK_ORDER_PREPARE_LOOP.toString())){
                    VerticleAbstractHandler verticleAbstractHandler = new VerticleAbstractHandler(siteId,100,()->taskOrderService.taskOrderPrepare(siteId));
                    verticleService.addVerticle(siteId,ThreadType.TASK_ORDER_PREPARE_LOOP.toString(),verticleAbstractHandler);
                }

                if(!verticleService.hasVerticle(siteId,ThreadType.TASK_ORDER_EXECUTE_LOOP.toString())){
                    VerticleAbstractHandler verticleAbstractHandler = new VerticleAbstractHandler(siteId,100,()->taskOrderService.doExecuteLoop(siteId));
                    verticleService.addVerticle(siteId,ThreadType.TASK_ORDER_EXECUTE_LOOP.toString(),verticleAbstractHandler);
                }
                //轮询任务，分发给适配器处理
                if (!verticleService.hasVerticle(siteId, ThreadType.ADAPTER_TASK_HANDLE_LOOP.toString())) {
                    verticleService.addVerticle(siteId, ThreadType.ADAPTER_TASK_HANDLE_LOOP.toString(),
                            new VerticleAbstractHandler(siteId, 50, () -> adapterTaskDistributeHandler.distributeTask(siteId)));
                }

                //恢复触发器线程
                customTriggerService.loadTrigger(siteId); //加载触发器进内存
                customTriggerService.customTriggerThread(siteId);


//                Thread rcsInfo = commonSiteMemory.getThreadByType(ThreadType.RCS_INFO);
//                if (rcsInfo == null || !rcsInfo.isAlive()){
//                    rmsLogService.debug(siteId, "platform准备启动Site[{}]地图回放线程",siteId);
//                    rcsInfo = new Thread(){
//                        @Override
//                        public void run(){trafficTaskService.saveRcsInfo(siteId);
//                        }
//                    };
//                    rcsInfo.setName(Util.getThreadName(siteId,ThreadType.RCS_INFO));
//                    commonSiteMemory.addTypeThread(ThreadType.RCS_INFO,rcsInfo);
//                    rcsInfo.start();
//                    rmsLogService.debug(siteId,"开启地图回放线程!");
//                }

                if (!verticleService.hasVerticle(siteId, ThreadType.STATION.toString())) {
                    verticleService.addVerticle(siteId, ThreadType.STATION.toString(),
                            new VerticleAbstractHandler(siteId, 100, true, () -> stationService.stationProxy(siteId)));
                }

                if (!verticleService.hasVerticle(siteId, ThreadType.STATION_TASK.toString())) {
                    verticleService.addVerticle(siteId, ThreadType.STATION_TASK.toString(),
                            new VerticleAbstractHandler(siteId, 500, () -> stationService.stationTask(siteId)));
                }


//                Thread deviceActionThread = commonSiteMemory.getThreadByType(ThreadType.DEVICE_STATUS_MONITOR);
//                if(deviceActionThread == null || !deviceActionThread.isAlive()){
//                    deviceActionThread = new Thread(){
//                        @Override
//                        public void run(){
//                            deviceService.executeDeviceAction(commonSiteMemory.getSiteId());
//                        }
//                    };
//                    deviceActionThread.setName(Util.getThreadName(commonSiteMemory.getSiteId(),ThreadType.DEVICE_STATUS_MONITOR));
//                    commonSiteMemory.addTypeThread(ThreadType.DEVICE_STATUS_MONITOR,deviceActionThread);
//                    deviceActionThread.start();
//                    rmsLogService.debug(commonSiteMemory.getSiteId(),"开启设备动作池!");
//                }

                /**
                 * 呼叫系统动作处理线程
                 */
                if(!verticleService.hasVerticle(siteId,ThreadType.SYSTEM_ACTION.toString())){
                    VerticleAbstractHandler verticleAbstractHandler = new VerticleAbstractHandler(siteId,100,()->systemActionService.executeSystemAction(commonSiteMemory.getSiteId()));
                    verticleService.addVerticle(siteId,ThreadType.SYSTEM_ACTION.toString(),verticleAbstractHandler);
                }

                if (!verticleService.hasVerticle(siteId, ThreadType.DEVICE_STATUS.toString())) {
                    verticleService.addVerticle(siteId, ThreadType.DEVICE_STATUS.toString(),
                            new VerticleAbstractHandler(siteId, 500, () -> deviceService.pushDeviceStatus(siteId)));
                }


                initPluginThread(siteId);
            }catch (Exception e){
                rmsLogService.error(siteId,"初始线程失败:{}!",Util.getExceptionInfo(e));
            }
        }
        //开启message线程
        //initMessageThread();
    }


    /**
     * 恢复内存急停数据
     */
    private void initEStop() {
        Map<Integer, CachedSiteMapDTO> allActiveMap = mapService.getAllActiveMap();
        if (CollectionUtils.isEmpty(allActiveMap)) {
            return;
        }
        Iterator<Map.Entry<Integer, CachedSiteMapDTO>> iterator = allActiveMap.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<Integer, CachedSiteMapDTO> entry = iterator.next();
            if (null != entry && null != entry.getValue() && null != entry.getValue().getMap()) {
                String mapId = entry.getValue().getMap().getId();
                List<EStop> eStopList = eStopService.getEStops(mapId);
                eStopService.saveMapEStop(entry.getKey(), mapId, eStopList, entry.getValue().getMap().getActiveFlag());

                List<LArea> lAreas = lAreaService.getLAreas(mapId);
                lAreaService.saveMapLArea(entry.getKey(), mapId, lAreas, entry.getValue().getMap().getActiveFlag());
            }
        }
    }

    /**
     * 翻译信息初始化
     */
    private void i18nTranslationInit() {
        try {
            rmsLogService.debug(null,"准备初始化中台的翻译文件");
            i18nService.translationInIt();
        } catch (RMSException e) {
            rmsLogService.warn(null,"wcs本地i18n Translation初始化异常,信息:{}", e.getMessage());
        } catch (Exception e) {
            rmsLogService.error(null,"wcs本地i18n Translation初始化出现意料外的异常,信息:{}", e.getMessage());
        }
    }

    /**
     * 翻译信息初始化
     */
    private void clientTimezoneIdInit() {
        try {
//            Set<Integer> siteIds = mapService.getActiveMapsiteId();
//            if (CollectionUtils.isEmpty(siteIds)) {
//                return;
//            }
//            CommonSiteMemory commonSiteMemory;
//            for (Integer siteId : siteIds) {
//                String timezoneId = formTemplateService.getParamValue(siteId, "All", TemplateConstant.CLIENT_TIMEZONE_ID, "");
//                commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
//                commonSiteMemory.setTimeZoneId(timezoneId);
//            }
            TimeZone systemTime = timeZoneRepository.findById("system").orElse(null);
            String systemTimeZone;
            if(systemTime == null){
                systemTimeZone = java.util.TimeZone.getDefault().getID();
            }else {
                systemTimeZone = systemTime.getSystemTimeZone();
            }
            GlobalMemory.timeZoneId = systemTimeZone;
            if(systemTimeZone != null){
                int offset = java.util.TimeZone.getTimeZone(systemTimeZone).getRawOffset();
                GlobalMemory.zoneId = offset/3600000;
            }
//            java.util.TimeZone currentTimeZone = java.util.TimeZone.getDefault();
            java.util.TimeZone.setDefault(java.util.TimeZone.getTimeZone(systemTimeZone));
//            java.util.TimeZone nextTimeZone = java.util.TimeZone.getDefault();
//            if(currentTimeZone!=null && nextTimeZone!=null && !nextTimeZone.equals(currentTimeZone)){
//                //timezone change need to reload logback xml for correcting timezone
//                LoggerContext context = (LoggerContext) LoggerFactory.getILoggerFactory();
//                context.reset();
//            }
        } catch (RMSException e) {
            rmsLogService.warn(null,"wcs本地client timezone id初始化异常,信息:{}", e.getMessage());
        } catch (Exception e) {
            rmsLogService.error(null,"wcs本地client timezone id初始化出现意料外的异常,信息:{}", e.getMessage());
        }
    }

    /**
     * 充电参数初始化
     */
    private void chargingStrategyInit(Set<Integer> siteIdList) {
        if (!CollectionUtils.isEmpty(siteIdList)) {
            for (Integer siteId : siteIdList) {
                rmsLogService.debug(siteId, "充电参数初始化");
                try {
                    chargingStrategyService.initStrategyBySiteId(siteId);
                }catch (Exception e){
                    rmsLogService.error(null,"siteId{}初始充电参数出现异常:{}",siteId,Util.getExceptionInfo(e));
                }
            }
        }
    }

    /**
     * 恢复插件内存
     */
    private void initPluginMemory(){
        try {
            Map<String,MemoryInitService> memoryInitServiceMap = SpringUtil.getApplicationContext().getBeansOfType(MemoryInitService.class);
            //rmsLogService.debug(null,"恢复插件内存[{}]",Util.GSON.toJson(memoryInitServiceMap));
            if(!CollectionUtils.isEmpty(memoryInitServiceMap)){
                for(Map.Entry<String,MemoryInitService> memoryInitServiceEntry : memoryInitServiceMap.entrySet()){
                    String key = memoryInitServiceEntry.getKey();
                    MemoryInitService memoryInitService = memoryInitServiceEntry.getValue();
                    rmsLogService.debug(null,"恢复插件[{}]内存",key);
                    try {
                        memoryInitService.initMemory();
                    }catch (Throwable e){
                        rmsLogService.error(null,"恢复插件{}内存失败:{}",key,Util.getExceptionInfo(e));
                    }
                }
            }
        }catch (Throwable e){
            rmsLogService.error(null,"获取插件init方法失败:{}",Util.getExceptionInfo(e));
        }
    }

    /**
     * init插件线程
     * @param siteId
     */
    private void initPluginThread(Integer siteId){
        try {
            Map<String,MemoryInitService> memoryInitServiceMap = SpringUtil.getApplicationContext().getBeansOfType(MemoryInitService.class);
            //rmsLogService.debug(null,"恢复插件内存[{}]",Util.GSON.toJson(memoryInitServiceMap));
            if(!CollectionUtils.isEmpty(memoryInitServiceMap)){
                for(Map.Entry<String,MemoryInitService> memoryInitServiceEntry : memoryInitServiceMap.entrySet()){
                    String key = memoryInitServiceEntry.getKey();
                    MemoryInitService memoryInitService = memoryInitServiceEntry.getValue();
                    rmsLogService.debug(siteId,"恢复插件[{}]线程",key);
                    try {
                        memoryInitService.initThread(siteId);
                    }catch (Throwable e){
                        rmsLogService.error(siteId,"恢复插件{}线程失败:{}",key,Util.getExceptionInfo(e));
                    }
                }
            }
        }catch (Throwable e){
            rmsLogService.error(siteId,"获取插件init线程方法失败:{}",Util.getExceptionInfo(e));
        }
    }

    /**
     * 恢复插件翻译
     */
    private void initPluginTranslation(){
        try {
            Map<String,MemoryInitService> memoryInitServiceMap = SpringUtil.getApplicationContext().getBeansOfType(MemoryInitService.class);
            //rmsLogService.debug(null,"恢复插件翻译[{}]",Util.GSON.toJson(memoryInitServiceMap));
            if(!CollectionUtils.isEmpty(memoryInitServiceMap)){
                for(Map.Entry<String,MemoryInitService> memoryInitServiceEntry : memoryInitServiceMap.entrySet()){
                    String key = memoryInitServiceEntry.getKey();
                    MemoryInitService memoryInitService = memoryInitServiceEntry.getValue();
                    rmsLogService.debug(null,"恢复插件[{}]翻译",key);
                    try {
                        memoryInitService.initTranslation();
                    }catch (Throwable e){
                        rmsLogService.error(null,"恢复插件{}内存失败:{}",key,Util.getExceptionInfo(e));
                    }
                }
            }
        }catch (Throwable e){
            rmsLogService.error(null,"获取插件init方法失败:{}",Util.getExceptionInfo(e));
        }
    }

    private void initAdapter(){
        try {
            Map<String,AdapterInfoInter> adapterInfoInterMap = SpringUtil.getApplicationContext().getBeansOfType(AdapterInfoInter.class);
            if(!CollectionUtils.isEmpty(adapterInfoInterMap)){
                for(Map.Entry<String,AdapterInfoInter> adapterInfoInterEntry : adapterInfoInterMap.entrySet()){
                    String key = adapterInfoInterEntry.getKey();
                    AdapterInfoInter adapterInfoInter = adapterInfoInterEntry.getValue();
                    rmsLogService.debug(null,"获取适配器[{}]信息",key);
                    try {
                        AdapterType adapterType = adapterInfoInter.registeredAdapter();
                        AbstractService abstractService = SpringUtil.getBean(AbstractServiceImpl.class);
                        if(adapterType != null && abstractService != null){
                            ResultDTO resultDTO = abstractService.adapterRegister(adapterType);
                            if(resultDTO != null && "-1".equals(resultDTO.getCode())){
                                rmsLogService.debug(null,"适配器[{}]注册失败:{}",key,resultDTO.getMessage());
                            }
                        }
                    }catch (Throwable e){
                        rmsLogService.error(null,"获取适配器{}内存失败:{}",key,Util.getExceptionInfo(e));
                    }
                    try {
                        adapterInfoInter.initAdapter();
                    }catch (Throwable e){
                        rmsLogService.error(null,"适配器{}初始化失败:{}",key,Util.getExceptionInfo(e));
                    }
                }
            }
        }catch (Throwable e){
            rmsLogService.error(null,"获取适配器内存失败:{}",Util.getExceptionInfo(e));
        }
    }

    public boolean tryLock(Verification verification){

        if(verification != null && verification.getSystemInfoDTO() != null){
            try {
//                LimitValidationDTO limitValidationDTO = systemInfoService.checkExpiryTime(verification.getSystemInfoDTO());
//                if(limitValidationDTO != null && !limitValidationDTO.isValid()){
//                    rmsLogService.debug(null,"系统启动失败,"+limitValidationDTO.getMessage());
//                    return false;
//                }
//                LimitValidationDTO message = systemInfoService.checkRegions();
//                if(message != null && !message.isValid()){
//                    rmsLogService.debug(null,"系统启动失败,"+message.getMessage());
//                    return false;
//                }
            }catch (Exception e){
                rmsLogService.debug(null,"系统启动失败，验证授权异常:{}！",Util.getExceptionInfo(e));
                return false;
            }
        }

        boolean flag =  acquire(SITE_LOCK,70000,currentUrl);
        if(flag){
            Update update = new Update();
            update.set("flag",false);
            mongoTemplate.updateMulti(new Query(),update,DaoLockDetail.class);
        }
        DaoLockDetail daoLockDetail = new DaoLockDetail();
        daoLockDetail.setKey(currentUrl);
        daoLockDetail.setFlag(flag);
        daoLockDetail.setTime(System.currentTimeMillis());
        try {
            UriComponents uriComponents = UriComponentsBuilder.fromUriString(currentUrl).build();
            String ip = uriComponents.getHost();
            int port = uriComponents.getPort();
            daoLockDetail.setIp(ip);
            daoLockDetail.setPort(port);
        }catch (Exception e){
            rmsLogService.error(null,"抢锁解析url失败:{}",Util.getExceptionInfo(e));
        }
        daoLockDetailRepository.save(daoLockDetail);
        return flag;
    }

    public boolean acquire(String key, long expiration, String token) {
        Query query = Query.query(Criteria.where("key").is(key));
        Update update = new Update()
                .setOnInsert("key", key)
                .setOnInsert("token", token);

        FindAndModifyOptions options = new FindAndModifyOptions().upsert(true)
                .returnNew(true);
        DaoLock doc = mongoTemplate.findAndModify(query, update, options,
                DaoLock.class);
        boolean locked = doc.getToken() != null && doc.getToken().equals(token);
        List<IndexInfo> indexInfos = mongoTemplate.indexOps("DaoLock").getIndexInfo();
        String indexKey = null;
        if(!CollectionUtils.isEmpty(indexInfos)){
            for(IndexInfo info : indexInfos){
                if(key.equals(info.getName())){
                    if(!CollectionUtils.isEmpty(info.getIndexFields())){
                        for(IndexField indexField : info.getIndexFields()){
                            if(indexField.getKey().contains(token)){
                                indexKey = indexField.getKey();
                            }
                        }
                    }
                }
            }
        }

        if(locked){
            refresh(key, token, expiration);
        }
        long time = 0;
        if(!StringUtils.isEmpty(indexKey)){
            time = Long.parseLong(indexKey.replace(token,""));
        }
        // 如果已过期
        if (!locked && time < System.currentTimeMillis()) {
            DeleteResult deleted = this.mongoTemplate.remove(
                    Query.query(Criteria.where("key").is(key)
                            .and("token").is(doc.getToken())),
                    DaoLock.class);
            if (deleted.getDeletedCount() >= 1) {
                // 成功释放锁， 再次尝试获取锁
                return this.acquire(key, expiration, token);
            }
        }

        return locked;
    }

    public void refresh(String key, String token,
                           long expiration) {
        String collectionName = "DaoLock";
        String indexKey = token+(System.currentTimeMillis() + expiration);
        mongoTemplate.indexOps(collectionName).dropAllIndexes();
        Index index = new Index();
        index.on(indexKey, Sort.Direction.ASC);
        index.named(key);
        mongoTemplate.indexOps(collectionName).ensureIndex(index);
    }

    /**
     * 恢复载具内存
     *
     * @param load
     */
    public void recoverLoad(CommonSiteMemory commonSiteMemory,Load load,Layout layout) {
        if (load.getId() == null) {
            return;
        }
        LoadSpecification loadSpecification = commonSiteMemory.getLoadSpecification(load.getLoadSpecificationCode());
        //有规格才进行恢复到内存
        if (loadSpecification != null) {
            load.setType(loadSpecification.getLoadTypeCode());
            if (load.getStorageUniqueId() != null) {
                Storage storage = commonSiteMemory.getStorageById(load.getStorageUniqueId());
                String storageType = null;
                if (storage != null) {
                    storageType = storage.getStorageType();
                } else if (load.getStorageUniqueId().contains(ParamType.GROUND.toString())) {
                    storageType = ParamType.GROUND.toString();
                }
                if (storageType != null) {
                    SysCell sysCell = layout.getSysCellMap().get(load.getLocationId());
                    storageLockService.lockStorageForLoad(load.getStorageUniqueId(), sysCell, load, storageType);
                }
            }
        }
        if(load.getLocationId() != null && load.getAreaCode() == null){
            SysCell sysCell = layout.getSysCellMap().get(load.getLocationId());
            if(sysCell != null){
                load.setAreaCode(sysCell.getAreaCode());
                loadRepository.save(load);
            }
        }
        commonSiteMemory.getLoadMap().put(load.getId(),load);
    }

    public void initVehicleAction(){
        StringBuilder stringBuilder = new StringBuilder();
        try {
            ClassPathResource classPathResource = new ClassPathResource("default_vehicle_action.json");
            InputStreamReader inputStreamReader = new InputStreamReader(classPathResource.getInputStream(), StandardCharsets.UTF_8);
            BufferedReader bufferedReader = new BufferedReader(inputStreamReader);
            String tmp;
            while ((tmp = bufferedReader.readLine()) != null) {
                stringBuilder.append(tmp);
            }
            bufferedReader.close();

            Type type = new TypeToken<List<ActionModel>>() {
            }.getType();
            List<ActionModel> actionModels = Util.GSON.fromJson(stringBuilder.toString(), type);
            if (!CollectionUtils.isEmpty(actionModels)) {
                for (ActionModel actionModel : actionModels) {
                    GlobalMemory.defaultVehicleActionModelMap.put(actionModel.getActionCode(), actionModel);
                }
            }
        } catch (Exception e) {
            rmsLogService.error(null, "默认小车动作初始化时发生异常:{}", e.getMessage());
        }
    }
}
