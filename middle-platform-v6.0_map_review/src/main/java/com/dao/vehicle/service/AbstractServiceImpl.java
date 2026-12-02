package com.dao.vehicle.service;


import com.dao.alert.entity.AlertItemType;
import com.dao.alert.entity.AlertType;
import com.dao.common.error.ErrorDefinitionRepository;
import com.dao.common.error.ErrorDefinitionService;
import com.dao.entity.error.ErrorDefinition;
import com.dao.entity.error.ErrorLevel;
import com.dao.mapc.CSingleton;
import com.dao.matrixMap.entity.SysCell;
import com.dao.template.entity.Tab;
import com.dao.webhook.entity.WebHookMessage;
import com.google.gson.reflect.TypeToken;
import com.dao.alert.AlertCenterService;
import com.dao.alert.repository.AlertCenterRepository;
import com.dao.charger.service.IdleHoursStrategyService;
import com.dao.common.BasicConstant;
import com.dao.common.ResultCode;
import com.dao.common.exception.RMSException;
import com.dao.common.topic.WebHookTopic;
import com.dao.dto.msg.VehicleLoadStorageDTO;
import com.dao.entity.action.ParamType;
import com.dao.entity.adapter.AdapterType;
import com.dao.entity.load.Load;
import com.dao.entity.load.LoadType;
import com.dao.entity.model.VehicleModel;
import com.dao.entity.resource.ResourceGroup;
import com.dao.entity.storage.Storage;
import com.dao.entity.storage.StorageType;
import com.dao.entity.vehicle.*;
import com.dao.entity.vehicle.info.ModuleInfo;
import com.dao.entity.vehicle.status.RegisterStatus;
import com.dao.interceptor.UserThreadLocalManager;
import com.dao.load.*;
import com.dao.matrixMap.MatrixMapService;
import com.dao.matrixMap.entity.Cell;
import com.dao.matrixMap.entity.Layout;
import com.dao.resource.service.ResourceGroupService;
import com.dao.resource.service.StorageLockService;
import com.dao.task.entity.VehicleTask;
import com.dao.translate.I18nService;
import com.dao.util.*;
import com.dao.vehicle.adapter.AdapterVehicleService;
import com.dao.vehicle.dto.VehicleDetailDTO;
import com.dao.vehicle.dto.VehicleWorkStatusDTO;
import com.dao.dto.base.ResultDTO;
import com.dao.common.log.RMSLogService;
import com.dao.dto.msg.VehicleStatusDTO;
import com.dao.memory.CommonSiteMemory;
import com.dao.memory.CommonSiteMemoryManager;
import com.dao.memory.GlobalMemory;
import com.dao.message.MessagePub;
import com.dao.webhook.dto.LoadChangePushDTO;
import com.dao.webhook.eventhanlder.RMSEventBus;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.PathResource;
import org.springframework.stereotype.Component;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.lang.reflect.Type;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * @author wangrifeng
 * @description:
 * @date 2020/09/15
 */
@Slf4j
@Component
public class AbstractServiceImpl implements AbstractService {

    private RMSLogService rmsLogService;

    @Autowired
    ErrorDefinitionRepository errorDefinitionRepo;

    @Autowired
    ErrorDefinitionService errorDefinitionService;


    @Autowired
    void initLog(RMSLogService rmsLogService) {
        rmsLogService.setLog(log);
        this.rmsLogService = rmsLogService;
    }

    @Autowired
    private MessagePub messagePub;

    @Autowired
    private CommonSiteMemoryManager commonSiteMemoryManager;

    @Autowired
    private VehicleService vehicleService;

    @Autowired
    private MatrixMapService mapService;

    @Autowired
    private LoadService loadService;

    @Autowired
    private ResourceGroupService resourceGroupService;

    @Autowired
    private IdleHoursStrategyService idleHoursStrategyService;

    @Autowired
    private I18nService i18nService;

    @Autowired
    private AlertCenterRepository alertCenterRepository;

    @Autowired
    private AlertCenterService alertCenterService;

    @Autowired
    private RMSEventBus rmsEventBus;

    @Autowired
    private AdapterVehicleService adapterVehicleService;

    @Autowired
    private StorageLockService storageLockService;

    @Override
    public ResultDTO vehicleLogin(VehicleStatusDTO vehicleStatusDTO) {
        Integer siteId = vehicleStatusDTO.getSiteId();
        rmsLogService.info(siteId, "发现小车信息:[{}]", Util.GSON.toJson(vehicleStatusDTO));
        return vehicleService.vehicleLogin(vehicleStatusDTO);
    }

    @Override
    public ResultDTO connectVehicle(VehicleStatusDTO vehicleStatusDTO, RegisterStatus registerStatus) {
        //非举升状态
        ResultDTO resultDTO = new ResultDTO();
        Integer siteId = vehicleStatusDTO.getSiteId();
        String vehicleCode = vehicleStatusDTO.getVehicleCode();
        String vehicleAdapter = vehicleStatusDTO.getAdapterType();
        if(vehicleAdapter == null){
            rmsLogService.debug(siteId,"小车[{}]登陆缺少必填字段!",vehicleCode);
            resultDTO.setCode("-1");
            resultDTO.setMessage("小车["+vehicleCode+"]登陆缺少必填字段!");
            rmsLogService.warn(siteId,"小车["+vehicleCode+"]登陆缺少必填字段!");
            return resultDTO;
        }
        if(!BasicConstant.SIMULATOR.equals(vehicleAdapter) && !GlobalMemory.adapterTypes.containsKey(vehicleAdapter)){
            resultDTO.setCode("-1");
            resultDTO.setMessage("小车["+vehicleCode+"]无法登陆,适配器未注册!");
            rmsLogService.warn(siteId,"小车["+vehicleCode+"]无法登陆,适配器未注册!");
            return resultDTO;
        }
        rmsLogService.debug(vehicleStatusDTO.getSiteId(),"收到小车connect消息:[{}]",Util.GSON.toJson(vehicleStatusDTO));
        String key = "VEHICLE_SAVE_LOCKER_" + vehicleAdapter + "_" + vehicleCode;
        boolean lockSuccess = ReentrantLockUtil.tryLock(key);
        if (lockSuccess) {
            //防止重复登录
            try {
                //查找
                List<VehicleModel> vehicleModels = vehicleService.findAllVehicleModelByAdapterType(siteId,vehicleAdapter);
                List<Vehicle> vehicles = new ArrayList<>();
                if(!CollectionUtils.isEmpty(vehicleModels)){
                    for(VehicleModel vehicleModel : vehicleModels){
                        List<Vehicle> results = vehicleService.findVehicleByVehicleCodeAndVehicleModel(vehicleCode,vehicleModel.getCode());
                        if(!CollectionUtils.isEmpty(results)){
                            vehicles.addAll(results);
                        }
                    }
                }
                vehicles = vehicles.stream().filter(vehicle -> {
                    if(vehicleStatusDTO.getVehicleCode() != null){
                        return vehicle.getVehicleCode().equals(vehicleStatusDTO.getVehicleCode());
                    }else{
                        return vehicleStatusDTO.getFindParams() != null && vehicleStatusDTO.getFindParams().get("ip") != null
                                && vehicle.getFindParams() != null && vehicle.getFindParams().get("ip") != null
                                && vehicleStatusDTO.getFindParams().get("ip").equals(vehicle.getFindParams().get("ip"));
                    }
                }).collect(Collectors.toList());
                if(CollectionUtils.isEmpty(vehicles)){
                    Map<String,String> findParams = vehicleStatusDTO.getFindParams();
                    if(vehicleStatusDTO.getVehicleCode() != null){
                        Vehicle vehicle = new Vehicle();
                        vehicle.setVehicleCode(vehicleCode);
                        vehicle.setVehicleType(vehicleStatusDTO.getVehicleType());
                        vehicle.setVehicleModel(vehicleStatusDTO.getVehicleModel());
                        vehicle.setIsSimulator(vehicleStatusDTO.getIsSimulator());
                        vehicle.setSiteId(siteId);
                        vehicle.setBrand(vehicleStatusDTO.getBrand());
                        vehicle.setFindType(vehicleStatusDTO.getFindType());
                        vehicle.setFindParams(vehicleStatusDTO.getFindParams());
                        vehicle.setBaseInfo(vehicleStatusDTO.getBaseInfo());
                        vehicle.setTimeStamp(vehicleStatusDTO.getUpdateTime());
                        vehicle.setRegisterStatus(registerStatus);
                        VehicleInfo vehicleInfo = new VehicleInfo();
                        vehicleInfo.setVehicleCode(vehicleCode);
                        vehicleInfo.setSiteId(siteId);
                        vehicleInfo.setVehicleType(vehicle.getVehicleType());
                        vehicleInfo.setVehicleModel(vehicle.getVehicleModel());
                        vehicleInfo.setDirection(vehicleStatusDTO.getAngle());
                        vehicleInfo.setBattery(vehicleStatusDTO.getBattery());
                        vehicleInfo.setBatteryVoltage(vehicleStatusDTO.getBatteryVoltage());
                        vehicleInfo.setBatteryTemperature(vehicleStatusDTO.getBatteryTemperature());
                        vehicleInfo.setCurrentNaviId(vehicleStatusDTO.getCurrentNaviId());
                        vehicleInfo.setCurrentMapId(vehicleStatusDTO.getMapId());
                        vehicleInfo.setX(vehicleStatusDTO.getX());
                        vehicleInfo.setY(vehicleStatusDTO.getY());
                        vehicleInfo.setNx(vehicleStatusDTO.getNx());
                        vehicleInfo.setNy(vehicleStatusDTO.getNy());
                        if(!CollectionUtils.isEmpty(vehicleStatusDTO.getContainers())){
                            vehicleInfo.setContainers(vehicleStatusDTO.getContainers());
                        }
                        String id = Util.createId(vehicleAdapter,vehicleCode);
                        vehicle.setId(id);
                        vehicleInfo.setId(id);
                        GlobalMemory.unRegisterVehicleMap.put(id,vehicle);
                        GlobalMemory.unRegisterVehicleInfoMap.put(id,vehicleInfo);
                        if(findParams != null){
                            String ip = findParams.get("ip");
                            //String port = findParams.get("port");
                            if(!StringUtils.isEmpty(ip)){
                                String old = Util.createId(vehicleAdapter,ip);
                                GlobalMemory.connectingVehicleMap.remove(old);
                            }
                        }
                    }else{
                        if(findParams != null && findParams.get("ip") != null){
                            //看下未注册的小车里面有没有
                            String ip = findParams.get("ip");
                            //String port = findParams.get("port");
                            List<String> unRegisterIp = GlobalMemory.unRegisterVehicleMap.values().stream().filter(vehicle -> !CollectionUtils.isEmpty(vehicle.getFindParams()) && !StringUtils.isEmpty(vehicle.getFindParams().get("ip"))).map(vehicle -> vehicle.getFindParams().get("ip")).collect(Collectors.toList());
                            CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
                            List<String> registerIp = commonSiteMemory.getVehicleMap().values().stream().filter(vehicle -> !CollectionUtils.isEmpty(vehicle.getFindParams()) && !StringUtils.isEmpty(vehicle.getFindParams().get("ip"))).map(vehicle -> vehicle.getFindParams().get("ip")).collect(Collectors.toList());
                            if(!unRegisterIp.contains(ip) && !registerIp.contains(ip)){
                                String id = Util.createId(vehicleAdapter,ip);
                                Vehicle vehicle = new Vehicle();
                                vehicle.setVehicleCode(id);
                                vehicle.setVehicleType(vehicleStatusDTO.getVehicleType());
                                vehicle.setVehicleModel(vehicleStatusDTO.getVehicleModel());
                                vehicle.setIsSimulator(vehicleStatusDTO.getIsSimulator());
                                vehicle.setSiteId(siteId);
                                vehicle.setBrand(vehicleStatusDTO.getBrand());
                                vehicle.setFindType(vehicleStatusDTO.getFindType());
                                vehicle.setFindParams(vehicleStatusDTO.getFindParams());
                                vehicle.setBaseInfo(vehicleStatusDTO.getBaseInfo());
                                vehicle.setTimeStamp(vehicleStatusDTO.getUpdateTime());
                                vehicle.setRegisterStatus(registerStatus);
                                vehicle.setId(id);
                                GlobalMemory.connectingVehicleMap.put(id,vehicle);
                                registerStatus = RegisterStatus.connecting;
                            }
                        }else{
                            resultDTO.setCode("-1");
                            resultDTO.setMessage("小车连接既没有小车id，也没有ip和port!");
                            rmsLogService.warn(siteId,"小车连接既没有小车id，也没有ip和port!");
                            return resultDTO;
                        }
                    }
                }else{
                    registerStatus = RegisterStatus.register;
                }
            } catch (Exception e) {
                resultDTO.setCode("-1");
                resultDTO.setMessage("小车["+vehicleCode+"]登陆出现异常!");
                rmsLogService.errorOnly(siteId, e, "小车[{}]登录发生错误:{}", vehicleCode, Util.getExceptionInfo(e));
                return resultDTO;
            } finally {
                ReentrantLockUtil.unLock(key);
            }
        }else{
            rmsLogService.error(siteId,"小车[{}]登陆未能获取到同步锁!",vehicleCode);
            resultDTO.setCode("-1");
            resultDTO.setMessage("FIELD");
            return resultDTO;
        }
        resultDTO.setCode("1");
        resultDTO.setMessage("SUCCESS");
        resultDTO.setData(registerStatus);
        return resultDTO;
    }

    @Override
    public ResultDTO adapterRegister(AdapterType adapterType) {
        rmsLogService.debug(null,"收到adapter注册信息[{}]!",Util.GSON.toJson(adapterType));
        ResultDTO resultDTO = new ResultDTO();
        resultDTO.setCode("-1");
        //授权验证
        if(adapterType == null){
            resultDTO.setMessage("adapterType not found");
            return resultDTO;
        }
        if(adapterType.getAdapterType() == null){
            resultDTO.setMessage("adapterTypeId not found");
            return resultDTO;
        }
        if(adapterType.getVehicleType() == null){
            resultDTO.setMessage("vehicleType not found");
            return resultDTO;
        }
        VehicleType vehicleType1 = adapterType.getVehicleType();
        //验证授权
        if(vehicleType1.getCode() == null){
            resultDTO.setMessage("vehicleType code not found");
            return resultDTO;
        }
        if(vehicleType1.getSupportScene() == null){
            resultDTO.setMessage("vehicleType "+vehicleType1.getCode()+" supportScene not found");
            return resultDTO;
        }
        //todo 验证授权
        //数据库有vehicleType则使用数据库的
        if(!GlobalMemory.adapterTypes.containsKey(adapterType.getAdapterType())){
            String adapterKey = adapterType.getAdapterKey();
            if(adapterKey == null){
                adapterKey = adapterType.getAdapterType();
            }
            GlobalMemory.adapterTypes.put(adapterType.getAdapterType(),adapterKey);
        }

        vehicleType1.setPredefined(true);
        GlobalMemory.vehicleTypeMap.put(vehicleType1.getCode(),vehicleType1);

        List<VehicleModel> vehicleModels = adapterType.getVehicleModels();
        if(!CollectionUtils.isEmpty(vehicleModels)){
            for(VehicleModel vehicleModel : vehicleModels){
                vehicleModel.setPredefined(true);
                GlobalMemory.vehicleModelMap.put(vehicleModel.getCode(),vehicleModel);
            }
        }

        if (!CollectionUtils.isEmpty(adapterType.getErrorDefinitions())) {
            Integer errorDefinitionCount = errorDefinitionRepo.countByAdapterType(adapterType.getAdapterType());
            if (0 == errorDefinitionCount) {
                List<ErrorDefinition> errorDefinitions = adapterType.getErrorDefinitions();
                if (!CollectionUtils.isEmpty(errorDefinitions)) {
                    for (ErrorDefinition errorDefinition : errorDefinitions) {
                        errorDefinitionService.addErrorDefinition(errorDefinition);
                    }
                }
            }
        } else {
            rmsLogService.debug(null, "适配器[{}]错误定义为空", adapterType.getAdapterType());
        }

        if (!CollectionUtils.isEmpty(adapterType.getTranslationDetail())) {

            Map<String, Map<String,String>> translation = adapterType.getTranslationDetail();
            try {
                String clone = Util.GSON.toJson(translation);
                Map<String,Map<String,String>> translationDetail = Util.GSON.fromJson(clone,new TypeToken<Map<String, Map<String, String>>>() {
                }.getType());
                if (translationDetail == null) {
                    throw new RMSException(ResultCode.FAILED.getCode(), "Get default translation fail");
                }
                Map<String,Map<String,String>> defaultTranslation = Util.GSON.fromJson(clone,new TypeToken<Map<String, Map<String, String>>>() {
                }.getType());
                commonSiteMemoryManager.saveTranslationDetail(translationDetail);
                commonSiteMemoryManager.saveDefaultTranslation(defaultTranslation);

            } catch (Exception e){
                rmsLogService.error(null,"初始化adapter[{}]翻译失败，原因[{}]",adapterType,Util.getExceptionInfo(e));
                throw new RuntimeException(e);
            }
        } else {
            rmsLogService.debug(null, "适配器[{}]翻译为空", adapterType.getAdapterType());
        }

        if (org.apache.commons.lang3.StringUtils.isNotEmpty(adapterType.getParamsTemplates())) {
            String paramsTemplates = adapterType.getParamsTemplates();

            Type type = new TypeToken<List<Tab>>() {
            }.getType();
            List<Tab> tabs = Util.GSON.fromJson(paramsTemplates, type);
            if (null != commonSiteMemoryManager.getTemplateTab(adapterType.getAdapterType())) {
                commonSiteMemoryManager.getTemplateTab(adapterType.getAdapterType()).addAll(tabs);
            } else {
                commonSiteMemoryManager.saveTemplateTab(adapterType.getAdapterType(),tabs);
            }
            rmsLogService.info(null,"场景:{} 系统参数template初始化",adapterType.getAdapterType());

        } else {
            rmsLogService.debug(null, "适配器[{}]参数列表为空", adapterType.getAdapterType());
        }

        resultDTO.setCode("0");
        return resultDTO;
    }

    @Override
    public ResultDTO changeVehicleStatus(VehicleStatusDTO vehicleStatusDTO) {
        //rmsLogService.trace(vehicleStatusDTO.getSiteId(),"收到小车[{}]状态变化消息[{}]!",vehicleStatusDTO.getVehicleCode(),Util.GSON.toJson(vehicleStatusDTO));
        boolean tryLogin = false;
        String adapterType = vehicleStatusDTO.getAdapterType();
        if(!StringUtils.isEmpty(adapterType) && vehicleStatusDTO.getVehicleCode() != null){
            if(vehicleStatusDTO.getVehicleModel() == null){
                tryLogin = true;
            }else{
                String vehicleUniqueId = null;
                if(vehicleStatusDTO.getSiteId() == null){
                    vehicleUniqueId = Util.createId(vehicleStatusDTO.getVehicleModel(),vehicleStatusDTO.getVehicleCode());
                    VehicleInfo vehicleInfo = GlobalMemory.unRegisterVehicleInfoMap.get(vehicleUniqueId);
                    if(vehicleInfo == null){
                        tryLogin = true;
                        for(Integer siteId : commonSiteMemoryManager.getSiteIds()){
                            CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
                            for(VehicleInfo info : commonSiteMemory.getVehicleInfoMap().values()){
                                if(info.getVehicleModel().equals(vehicleStatusDTO.getVehicleModel()) && info.getVehicleCode().equals(vehicleStatusDTO.getVehicleCode())){
                                    vehicleStatusDTO.setSiteId(info.getSiteId());
                                    tryLogin = false;
                                    break;
                                }
                            }
                        }

                    }
                }else{
                    vehicleUniqueId = Util.createId(vehicleStatusDTO.getSiteId(),vehicleStatusDTO.getVehicleModel(),vehicleStatusDTO.getVehicleCode());
                    CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(vehicleStatusDTO.getSiteId());
                    VehicleInfo vehicleInfo = commonSiteMemory.getVehicleInfoMap().get(vehicleUniqueId);
                    if(vehicleInfo == null){
                        rmsLogService.debug(vehicleStatusDTO.getSiteId(),"收到车[{}]消息没有找到相关内存，需要重新登陆!",vehicleStatusDTO.getVehicleCode());
                        tryLogin = true;
                    }
                }
            }
        }
        if(tryLogin){
            return vehicleLogin(vehicleStatusDTO);
        }
        ResultDTO resultDTO = checkVehicleStatusDTO(vehicleStatusDTO);
        if("-1".equals(resultDTO.getCode())){
            return resultDTO;
        }
        try {
            Integer siteId = vehicleStatusDTO.getSiteId();
            CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
            VehicleInfo vehicleInfo = commonSiteMemory.getVehicleInfoMap().get(Util.createId(vehicleStatusDTO.getSiteId(),vehicleStatusDTO.getVehicleModel(),vehicleStatusDTO.getVehicleCode()));
            Cell currentCell = null;
            Float oldBatter = vehicleInfo.getBattery();
            if(vehicleStatusDTO.getCurrentNaviId() != null){

                Layout layout = mapService.getCachedActiveMapBySiteId(siteId);
                if(layout == null){
                    resultDTO.setCode("-1");
                    resultDTO.setMessage("地图加载失败!");
                    rmsLogService.trace(vehicleStatusDTO.getSiteId(),"未找到激活地图!");
                    return resultDTO;
                }

                currentCell = layout.getNaviCellMap().get(vehicleStatusDTO.getCurrentNaviId()+"-"+vehicleStatusDTO.getMapId());
                if(currentCell == null){
                    Map<String,Cell> cells = new HashMap<>();
                    VehicleModel vehicleModel = commonSiteMemory.getVehicleModel(vehicleInfo.getVehicleModel());
                    if(vehicleModel != null && vehicleModel.getSupportMapIds() != null){
                        for(String supportMapId : vehicleModel.getSupportMapIds()){
                            Cell c = layout.getNaviCellMap().get(vehicleStatusDTO.getCurrentNaviId()+"-"+supportMapId);
                            if(c != null){
                                cells.put(supportMapId,c);
                            }
                        }
                    }
                    if(CollectionUtils.isEmpty(cells)){
                        rmsLogService.error(siteId,"小车[{}]当前点位[{}]不在地图范围内!",vehicleInfo.getVehicleCode(),vehicleStatusDTO.getCurrentNaviId());
                    }else{
                        if(cells.size() == 1){
                            for(Map.Entry<String,Cell> entry : cells.entrySet()){
                                vehicleStatusDTO.setMapId(entry.getKey());
                                currentCell = entry.getValue();
                                break;
                            }
                        }else{
                            rmsLogService.error(siteId,"小车[{}]当前点位[{}]在多个楼层存在数据!",vehicleInfo.getVehicleCode(),vehicleStatusDTO.getCurrentNaviId());
                        }
                    }

                }
                if(!vehicleStatusDTO.getCurrentNaviId().equals(vehicleInfo.getCurrentNaviId()) || vehicleInfo.getArriveTime() < 1){
                    vehicleInfo.setArriveTime(System.currentTimeMillis());
                }
            }
            if(currentCell != null){
                vehicleInfo.setAreaCode(currentCell.getAreaCode());
                vehicleInfo.setCurrentLocationId(currentCell.getLocationId());
                vehicleInfo.setCurrentNaviId(currentCell.getNaviId());
                if(vehicleStatusDTO.getX() == null || vehicleStatusDTO.getY() == null){
                    vehicleInfo.setX(currentCell.getX());
                    vehicleInfo.setY(currentCell.getY());
                }else{
                    vehicleInfo.setX(vehicleStatusDTO.getX());
                    vehicleInfo.setY(vehicleStatusDTO.getY());
                }
                if(vehicleStatusDTO.getNx() == null || vehicleStatusDTO.getNy() == null){
                    vehicleInfo.setNx(currentCell.getNx());
                    vehicleInfo.setNy(currentCell.getNy());
                }else{
                    vehicleInfo.setNx(vehicleStatusDTO.getNx());
                    vehicleInfo.setNy(vehicleStatusDTO.getNy());
                }
            }else{
                vehicleInfo.setCurrentNaviId(vehicleStatusDTO.getCurrentNaviId());
                vehicleInfo.setX(vehicleStatusDTO.getX());
                vehicleInfo.setY(vehicleStatusDTO.getY());
                vehicleInfo.setNx(vehicleStatusDTO.getNx());
                vehicleInfo.setNy(vehicleStatusDTO.getNy());
            }
            if(vehicleStatusDTO.getMapId() != null){
                vehicleInfo.setCurrentMapId(vehicleStatusDTO.getMapId());
            }
            vehicleInfo.setDirection(vehicleStatusDTO.getAngle());
            vehicleInfo.setNaviDirection(vehicleStatusDTO.getNAngle());
            vehicleInfo.setBattery(vehicleStatusDTO.getBattery());
            vehicleInfo.setBatteryTemperature(vehicleStatusDTO.getBatteryTemperature());
            vehicleInfo.setBatteryVoltage(vehicleStatusDTO.getBatteryVoltage());
            vehicleInfo.setAdapterTaskStatus(vehicleStatusDTO.getAdapterTaskStatus());
            vehicleInfo.setEmergencyStop(vehicleStatusDTO.isEmergencyStop());
//            if (vehicleStatusDTO.getVehicleType() != null){
//                vehicleInfo.setVehicleType(vehicleStatusDTO.getVehicleType());
//            }
            vehicleInfo.setActionProgressMap(vehicleStatusDTO.getActionProgressMap());
            vehicleInfo.setTimeStamp(System.currentTimeMillis());
            vehicleInfo.setLoginNeedLock(vehicleStatusDTO.isLoginNeedLock());
            vehicleInfo.setSpeed((int) vehicleStatusDTO.getSpeed());

            messagePub.sendOneVehicle(vehicleInfo);
            //todo 查看锁格是否需要登陆或更新
            //todo 改变状态
            commonSiteMemory.lockAreaByVehicle(vehicleInfo);
            rmsLogService.trace(siteId,"收到小车[{}]消息,更新后内存[{}]!",vehicleStatusDTO.getVehicleCode(),Util.GSON.toJson(vehicleInfo));
            //判断是否记录 路径执行超时告警
            alertCenterService.recordPathActionTimeOutAlert(vehicleInfo,siteId);
            resultDTO.setCode("0");
        }catch (Exception e){
            rmsLogService.error(vehicleStatusDTO.getSiteId(),"处理小车[{}]信息异常:{}",vehicleStatusDTO.getVehicleCode(),Util.getExceptionInfo(e));
        }
        resultDTO.setCode("0");
        return resultDTO;
    }

    @Override
    public ResultDTO changeVehicleContainer(VehicleStatusDTO vehicleStatusDTO) {
        //rmsLogService.trace(vehicleStatusDTO.getSiteId(),"收到adapter更新小车[{}]容器信息[{}]",vehicleStatusDTO.getVehicleCode(),Util.GSON.toJson(vehicleStatusDTO));
        ResultDTO resultDTO = checkVehicleStatusDTO(vehicleStatusDTO);
        if("-1".equals(resultDTO.getCode())){
            return resultDTO;
        }
        try {
            CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(vehicleStatusDTO.getSiteId());
            VehicleInfo vehicleInfo = commonSiteMemory.getVehicleInfoMap().get(Util.createId(vehicleStatusDTO.getSiteId(),vehicleStatusDTO.getVehicleModel(),vehicleStatusDTO.getVehicleCode()));
            Vehicle vehicle = commonSiteMemory.getVehicleMap().get(vehicleInfo.getId());
            VehicleTask vehicleTask = commonSiteMemory.getTaskFromExecuteByVehicleCode(vehicleInfo.getVehicleCode(),vehicleInfo.getVehicleModel());
            List<Container> containers = vehicleInfo.getContainers();
            List<Load> loads = new ArrayList<>();
            if(!CollectionUtils.isEmpty(vehicleStatusDTO.getContainers())){
                VehicleModel vehicleModel = commonSiteMemory.getVehicleModel(vehicleInfo.getVehicleModel());
                List<String> supportTypeCode = vehicleModel.getSupportLoadTypes();
                for (Container container : vehicleStatusDTO.getContainers()){
                    Integer index = container.getIndex();
                    if(index == null){
                        continue;
                    }
                    if(index >= containers.size()){
                        alertCenterService.recordAlertCenter(AlertType.VEHICLE_ALERT, ErrorLevel.WARN,null,commonSiteMemory.getVehicleCurrentTaskId(vehicleInfo.getVehicleCode(),vehicleInfo.getVehicleModel()),vehicleInfo.getVehicleCode(),vehicleInfo.getVehicleType(),vehicleInfo.getVehicleModel(),vehicleInfo.getSiteId(),"noVehicleContainer","platform.vehicle.container.noIndex","platform.vehicle.container.noIndex", AlertItemType.SYSTEM);
                        continue;
                    }
                    String loadUniqueId = container.getLoadUniqueId();
                    String loadType = container.getLoadType();
                    String loadModel = container.getLoadModel();
                    if(loadUniqueId == null && container.getLoadCode() != null && !container.getLoadCode().equals("0")){
                        String loadId = container.getLoadCode();
                        if(!CollectionUtils.isEmpty(supportTypeCode)){
                            for(String loadTypeCode : supportTypeCode){
                                if(loadType == null || loadTypeCode.equals(loadType)){
                                    String id = Util.createId(vehicleInfo.getSiteId(),loadTypeCode,loadId);
                                    Load load = commonSiteMemory.getLoadById(id);
                                    if(load != null){
                                        loadUniqueId = id;
                                        if(loadType == null){
                                            loadType = loadTypeCode;
                                        }
                                        if(loadModel == null){
                                            loadModel = load.getLoadSpecificationCode();
                                        }
                                        break;
                                    }
                                }

                            }
                        }
                    }
                    if(container.getLoadUniqueId() == null){
                        container.setLoadUniqueId(loadUniqueId);
                    }
                    if(container.getLoadType() == null){
                        container.setLoadType(loadType);
                    }
                    if(container.getLoadModel() == null){
                        container.setLoadModel(loadModel);
                    }
                    containers.set(index,container);
                    if(loadUniqueId != null){
                        Load load = commonSiteMemory.getLoadById(loadUniqueId);
                        if(load != null){
                            //todo check载具是否是任务使用的载具
                            container.setLoadType(load.getType());
                            container.setLoadModel(load.getLoadSpecificationCode());
                            String taskId = null;
                            String createUser = null;
                            String orderCode = null;
                            if(vehicleTask!=null){
                                taskId = vehicleTask.getTaskId();
                                orderCode = vehicleTask.getCustomOrderCode();
                                createUser = vehicleTask.getCreatedByUser();
//                                if(CollectionUtils.isEmpty(vehicleTask.getLoads()) || !load.getType().equals(vehicleTask.getLoadType()) || !vehicleTask.getLoads().contains(load.getLoadCode())){
//                                    //添加任务告警
//                                    alertCenterService.recordAlertCenter(AlertType.VEHICLE_ALERT,ErrorLevel.WARN,null,taskId,vehicleInfo.getVehicleCode(),vehicleInfo.getVehicleType(),vehicleInfo.getAdapterType(),commonSiteMemory.getSiteId(),"VEHICLE_HAS_ERROR_LOAD",MessageConstant.PLATFORM_ALTER_VEHICLE_HAS_ERROR_LOAD,MessageConstant.PLATFORM_ALTER_VEHICLE_HAS_ERROR_LOAD,AlertItemType.SYSTEM,vehicleInfo.getVehicleCode(),load.getLoadCode(),taskId);
//                                }
                            }
                            if(createUser == null){
                                createUser = vehicleStatusDTO.getVehicleCode();
                            }
                            rmsLogService.trace(load.getSiteId(),"当前load[{}],更新容器,关联小车[{}],执行中任务Id[{}]",load.getId(),vehicle.getVehicleCode(),taskId);
                            //检查载具最新的流转记录 判断如果当前 来源货位 和 最新记录的目标货位 相同则记录新一条记录
//                            LoadCirculationRecord loadCirculationRecord = loadCirculationRecordRepository.findFirstBysiteIdAndLoadIdAndTaskIdAndLoadTypeOrderByUpdateTimeDesc(vehicleInfo.getSiteId(),load.getLoadCode(),taskId,load.getType());
                            //todo 内存中存放载具最新流转记录 进行比较
                            LoadCirculationRecord oldRecord = commonSiteMemory.getLoadCirculationRecord(load.getId());

                            if(oldRecord == null || oldRecord.getTargetType() == null || commonSiteMemory.getAllStorageType().containsKey(oldRecord.getTargetType())){
                                LoadCirculationRecord loadCirculationRecord = new LoadCirculationRecord();
                                loadCirculationRecord.setLoadCode(load.getLoadCode());
                                loadCirculationRecord.setLoadType(load.getType());
                                loadCirculationRecord.setLocationId(vehicleInfo.getCurrentLocationId());
                                loadCirculationRecord.setVehicleCode(vehicleStatusDTO.getVehicleCode());
                                loadCirculationRecord.setVehicleType(vehicleStatusDTO.getVehicleType());
                                loadCirculationRecord.setVehicleModel(vehicleStatusDTO.getVehicleModel());
                                if(oldRecord != null && oldRecord.getTargetCode() != null){
                                    loadCirculationRecord.setSourceType(oldRecord.getTargetType());
                                    loadCirculationRecord.setSourceCode(oldRecord.getTargetCode());
                                }else{
                                    String storageUniqueId = load.getStorageUniqueId();
                                    if(!StringUtils.isEmpty(storageUniqueId)){
                                        loadCirculationRecord.setSourceCode(storageUniqueId);
                                        Storage storage = commonSiteMemory.getStorageById(storageUniqueId);
                                        if(storage != null){
                                            loadCirculationRecord.setSourceType(storage.getStorageType());
                                        }else if(storageUniqueId.contains(ParamType.GROUND.toString())){
                                            loadCirculationRecord.setSourceType(ParamType.GROUND.toString());
                                        }
                                    }
                                }


                                loadCirculationRecord.setTargetType(container.getContainerType());
                                loadCirculationRecord.setTargetCode(String.valueOf(container.getIndex()));
                                loadCirculationRecord.setTaskId(taskId);
                                loadCirculationRecord.setSiteId(vehicleInfo.getSiteId());
                                loadCirculationRecord.setCreatedByUser(createUser);
                                loadCirculationRecord.setOrderCode(orderCode);
                                commonSiteMemory.saveLoadCirculationRecord(loadUniqueId,loadCirculationRecord);
                                GlobalMemory.vertx.executeBlocking(t->{
                                    loadService.saveLoadCirculationRecord(loadCirculationRecord);
                                },false);
                                //推送webHook
                                LoadChangePushDTO loadChangePushDTO = new LoadChangePushDTO();
                                loadChangePushDTO.setTaskId(taskId);
                                loadChangePushDTO.setSourceCode(loadCirculationRecord.getSourceCode());
                                loadChangePushDTO.setSourceType(loadCirculationRecord.getSourceType());
                                loadChangePushDTO.setOrderNumber(orderCode);
                                loadChangePushDTO.setTargetCode(loadCirculationRecord.getTargetCode());
                                loadChangePushDTO.setTargetType(loadCirculationRecord.getTargetType());
                                loadChangePushDTO.setLoadCode(load.getLoadCode());
                                loadChangePushDTO.setLoadType(load.getType());
                                loadChangePushDTO.setVehicleCode(vehicleInfo.getVehicleCode());
                                loadChangePushDTO.setVehicleType(vehicleInfo.getVehicleType());
                                loadChangePushDTO.setVehicleModel(vehicleInfo.getVehicleModel());
                                rmsEventBus.pubEvent(vehicleInfo.getSiteId(), WebHookTopic.PLATFORM_LOAD_CELL_CHANGE.toString(), new WebHookMessage(loadChangePushDTO),taskId,vehicle.getVehicleCode(),vehicle.getVehicleType(),vehicle.getVehicleModel());
                            }

                            storageLockService.unlockStoreCellsByLoadInVehicle(commonSiteMemory.getSiteId(),vehicleInfo.getAreaCode(),load.getId());
                            load.setLocationId(vehicleInfo.getCurrentLocationId());
                            load.setAreaCode(vehicleInfo.getAreaCode());
                            load.setAngle(container.getLoadAngle());
                            load.setStorageUniqueId(null);
                            loads.add(load);
                        }else {
                            rmsLogService.trace(vehicleStatusDTO.getSiteId(),"当前load[{}] 获取到的load为空",loadUniqueId);
                        }
                    }
                }
            }
//            if(vehicle.getIsSimulator() != null && vehicle.getIsSimulator()){
//                vehicleService.saveVehicleInfo(vehicleInfo);
//            }
            resultDTO.setCode("0");
            return resultDTO;
        }catch (Exception e){
            rmsLogService.error(vehicleStatusDTO.getSiteId(),"处理小车{}容器信息发生异常:{}",vehicleStatusDTO.getVehicleCode(),Util.getExceptionInfo(e));
        }
        resultDTO.setCode("0");
        return resultDTO;
    }

    @Override
    public ResultDTO changeLoadStorage(Integer siteId, String vehicleModel, String vehicleCode, String loadId, Integer loadAngle, String storageUniqueId) {
        ResultDTO resultDTO = new ResultDTO();
        resultDTO.setCode("-1");
        if(siteId == null || vehicleModel == null || vehicleCode == null || storageUniqueId == null){
            return resultDTO;
        }
        rmsLogService.trace(siteId,"收到车规格[{}]小车[{}]更新载具[{}][{}]位置信息[{}]",vehicleModel,vehicleCode,loadId,loadAngle,storageUniqueId);
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        VehicleInfo vehicleInfo = commonSiteMemory.getVehicleInfoMap().get(Util.createId(siteId,vehicleModel,vehicleCode));
        if(vehicleInfo == null){
            return resultDTO;
        }
        try{
            String loadUniqueId = null;
            VehicleModel model = commonSiteMemory.getVehicleModel(vehicleModel);
            List<String> supportTypeCode = model.getSupportLoadTypes();
            if(!CollectionUtils.isEmpty(supportTypeCode)){
                for(String loadTypeCode : supportTypeCode){
                    String id = Util.createId(vehicleInfo.getSiteId(),loadTypeCode,loadId);
                    Load load = commonSiteMemory.getLoadById(id);
                    if(load != null){
                        loadUniqueId = id;
                        break;
                    }
                }
            }
            Layout layout = mapService.getCachedActiveMapBySiteId(siteId);
            Load load = commonSiteMemory.getLoadById(loadUniqueId);
            if(load != null && load.getSiteId() != null){
                String storageType = null;
                Storage storage = commonSiteMemory.getStorageById(storageUniqueId);
                if(storage != null){
                    load.setStorageUniqueId(storage.getId());
                    load.setLocationId(storage.getLocationId());
                    SysCell sysCell = layout.getSysCellMap().get(storage.getLocationId());
                    if(sysCell != null){
                        load.setAreaCode(sysCell.getAreaCode());
                    }
                    storageType = storage.getStorageType();
                }else{
                    //判断载具类型
                    Cell currentCell = layout.getNaviCellMap().get(storageUniqueId+"-"+vehicleInfo.getCurrentMapId());
                    if(currentCell == null){
                        //检测下storageId是不是地面储位的id
                        if(storageUniqueId.contains(ParamType.GROUND.toString())){
                            int index = storageUniqueId.indexOf(ParamType.GROUND.toString());
                            String locationId = storageUniqueId.substring(1 + index + ParamType.GROUND.toString().length());
                            currentCell = layout.getSysCellMap().get(locationId).getCellMap().get(vehicleInfo.getCurrentMapId());
                        }
                    }
                    StorageType storageType1 = commonSiteMemory.getStorageType(ParamType.GROUND.toString());
                    if(storageType1 != null && storageType1.getSupportLoadTypes() != null && storageType1.getSupportLoadTypes().contains(load.getType()) && currentCell != null){
                        //地面支持放置当前载具
                        String id = Util.createId(siteId, ParamType.GROUND,currentCell.getLocationId());
                        storageUniqueId = id;
                        storageType = ParamType.GROUND.toString();
                        storage = commonSiteMemory.getStorageById(id);
                        if(storage != null){
                            load.setStorageUniqueId(storage.getId());
                            load.setLocationId(storage.getLocationId());
                            SysCell sysCell = layout.getSysCellMap().get(storage.getLocationId());
                            if(sysCell != null){
                                load.setAreaCode(sysCell.getAreaCode());
                            }
                        }else{
                            load.setStorageUniqueId(id);
                            load.setLocationId(currentCell.getLocationId());
                            load.setAreaCode(currentCell.getAreaCode());
                        }
                    }else{
                        rmsLogService.error(siteId,"小车[{}]放下载具[{}]未能识别储位[{}]",vehicleCode,loadId,storageUniqueId);
                    }
                }
                load.setAngle(loadAngle);
                GlobalMemory.vertx.executeBlocking(t->{
                    loadService.saveLoad(Collections.singletonList(load),true,true,true,siteId);
                },false);

                VehicleTask vehicleTask = commonSiteMemory.getTaskFromExecuteByVehicleCode(vehicleInfo.getVehicleCode(),vehicleInfo.getVehicleModel());
                String taskId = null;
                if(vehicleTask!=null){
                    //rmsLogService.trace(load.getSiteId(),"当前load[{}],更新载具,关联小车[{}],执行中任务Id[{}]",load.getId(),vehicleCode,vehicleTask.getTaskId());
                    taskId = vehicleTask.getTaskId();
                    LoadCirculationRecord oldRecord = commonSiteMemory.getLoadCirculationRecord(load.getId());
                    LoadCirculationRecord loadCirculationRecord = new LoadCirculationRecord();
                    loadCirculationRecord.setLoadCode(load.getLoadCode());
                    loadCirculationRecord.setLoadType(load.getType());
                    loadCirculationRecord.setLocationId(load.getLocationId());
                    loadCirculationRecord.setVehicleCode(vehicleInfo.getVehicleCode());
                    loadCirculationRecord.setVehicleType(vehicleInfo.getVehicleType());
                    loadCirculationRecord.setVehicleModel(vehicleInfo.getVehicleModel());
                    loadCirculationRecord.setVehicleCode(vehicleInfo.getVehicleCode());
                    if(oldRecord != null){
                        loadCirculationRecord.setSourceType(oldRecord.getTargetType());
                        loadCirculationRecord.setSourceCode(oldRecord.getTargetCode());
                    }
                    if(storageType != null){
                        loadCirculationRecord.setTargetType(storageType.toString());
                    }
                    loadCirculationRecord.setTargetCode(storageUniqueId);
                    loadCirculationRecord.setTaskId(taskId);
                    loadCirculationRecord.setSiteId(load.getSiteId());
                    loadCirculationRecord.setCreatedByUser(vehicleTask.getCreatedByUser());
                    loadCirculationRecord.setUpdateTime(LocalDateTime.now());
                    loadCirculationRecord.setOrderCode(vehicleTask.getCustomOrderCode());
                    commonSiteMemory.saveLoadCirculationRecord(loadUniqueId,loadCirculationRecord);
                    GlobalMemory.vertx.executeBlocking(t->{
                        loadService.saveLoadCirculationRecord(loadCirculationRecord);
                    },false);

                    //推送webHook
                    LoadChangePushDTO loadChangePushDTO = new LoadChangePushDTO();
                    loadChangePushDTO.setTaskId(taskId);
                    loadChangePushDTO.setSourceCode(loadCirculationRecord.getSourceCode());
                    loadChangePushDTO.setSourceType(loadCirculationRecord.getSourceType());
                    loadChangePushDTO.setOrderNumber(vehicleTask.getCustomOrderCode());
                    loadChangePushDTO.setTargetCode(loadCirculationRecord.getTargetCode());
                    loadChangePushDTO.setTargetType(loadCirculationRecord.getTargetType());
                    loadChangePushDTO.setLoadCode(load.getLoadCode());
                    loadChangePushDTO.setLoadType(load.getType());
                    loadChangePushDTO.setVehicleCode(vehicleInfo.getVehicleCode());
                    loadChangePushDTO.setVehicleType(vehicleInfo.getVehicleType());
                    loadChangePushDTO.setVehicleModel(vehicleInfo.getVehicleModel());
                    rmsEventBus.pubEvent(siteId, WebHookTopic.PLATFORM_LOAD_CELL_CHANGE.toString(), new WebHookMessage(loadChangePushDTO), taskId, vehicleCode, model.getVehicleType(),vehicleModel);

                }
            }else{
                rmsLogService.trace(siteId,"更新载具,当前load[{}]系统未获取到,拼接唯一值[{}]",loadId,loadUniqueId);
            }
            resultDTO.setCode("0");
        }catch (Exception e){
            rmsLogService.error(siteId,"更新载具[{}]位置信息异常:{}",loadId,Util.getExceptionInfo(e));
        }
        resultDTO.setCode("0");
        return resultDTO;
    }

    @Override
    public ResultDTO changeVehicleAndLoadAndStorageMemory(VehicleStatusDTO vehicleStatusDTO, VehicleLoadStorageDTO vehicleLoadStorageDTO) {
        long time = System.currentTimeMillis();
        //rmsLogService.trace(vehicleStatusDTO.getSiteId(),"准备更新小车[{}]内存!",vehicleStatusDTO.getVehicleCode());
        CSingleton.publishVehicleStatus(vehicleStatusDTO);

        ResultDTO resultDTO = changeVehicleStatus(vehicleStatusDTO);
        if(resultDTO.getCode().equals("-1")){
            return resultDTO;
        }
        long infoCost = System.currentTimeMillis()-time;
        if(infoCost >= 20){
            rmsLogService.trace(vehicleStatusDTO.getSiteId(),"更新小车[{}]位置完成,耗时:{}",vehicleStatusDTO.getVehicleCode(),infoCost);
        }
        time = System.currentTimeMillis();
        resultDTO = changeVehicleContainer(vehicleStatusDTO);
        long containerCost = System.currentTimeMillis()-time;
        if(containerCost >= 20){
            rmsLogService.trace(vehicleStatusDTO.getSiteId(),"更新小车[{}]容器完成,耗时:{}",vehicleStatusDTO.getVehicleCode(),containerCost);
        }
        time = System.currentTimeMillis();
        if(resultDTO.getCode().equals("-1")){
            return resultDTO;
        }
        if(vehicleLoadStorageDTO != null){
            resultDTO = changeLoadStorage(vehicleStatusDTO.getSiteId(),vehicleStatusDTO.getVehicleModel(),vehicleStatusDTO.getVehicleCode(),vehicleLoadStorageDTO.getLoadId(),vehicleLoadStorageDTO.getLoadAngle(),vehicleLoadStorageDTO.getStorageUniqueId());
        }
        long storageCost = System.currentTimeMillis() - time;
        if(storageCost >= 20){
            rmsLogService.trace(vehicleStatusDTO.getSiteId(),"更新小车[{}]载具位置完成,耗时:{}",vehicleStatusDTO.getVehicleCode(),storageCost);
        }
        return resultDTO;
    }

    @Override
    public ResultDTO updateVehicleBaseInfo(VehicleStatusDTO vehicleStatusDTO) {
//        Map<String, String> otherInfo = vehicleStatusDTO.getBaseInfo().getOtherInfo();
//        if (StringUtils.isEmpty(otherInfo.get("ip"))){
//            return null;
//        }
        ResultDTO resultDTO = checkVehicleStatusDTO(vehicleStatusDTO);
        if("-1".equals(resultDTO.getCode())){
            return resultDTO;
        }
        GlobalMemory.vertx.executeBlocking(f->{
            CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(vehicleStatusDTO.getSiteId());
            Vehicle vehicle = commonSiteMemory.getVehicleByVehicleCode(vehicleStatusDTO.getVehicleCode(),vehicleStatusDTO.getVehicleModel());
            boolean flag = false;
            if(vehicleStatusDTO.getBaseInfo() != null){
                if (vehicle.getBaseInfo() == null){
                    vehicle.setBaseInfo(vehicleStatusDTO.getBaseInfo());
                    flag = true;
                }else {
                    VehicleBaseInfo updateBaseInfo = vehicleStatusDTO.getBaseInfo();
                    Map<String, String> vehicleOtherInfo = vehicle.getBaseInfo().getOtherInfo();
                    if (updateBaseInfo.getOtherInfo() != null){
                        Map<String, String> otherInfo = updateBaseInfo.getOtherInfo();
                        vehicleOtherInfo.putAll(otherInfo);
                        flag = true;
                    }
                }
            }

            if(StringUtils.isEmpty(vehicle.getFindType()) && !StringUtils.isEmpty(vehicleStatusDTO.getFindType())){
                vehicle.setFindType(vehicleStatusDTO.getFindType());
                flag = true;
            }
            if(CollectionUtils.isEmpty(vehicle.getFindParams()) && !CollectionUtils.isEmpty(vehicleStatusDTO.getFindParams())){
                vehicle.setFindParams(vehicleStatusDTO.getFindParams());
                flag = true;
            }
            if(flag){
                vehicleService.saveVehicle(vehicle);
            }
        },false);
        resultDTO.setCode("0");
        return resultDTO;
    }

    @Override
    public void initAdapterTranslate(String translatePath, String adapterType) {
        if(StringUtils.isEmpty(translatePath)){
            return;
        }
        rmsLogService.info(null,"adapter[{}]翻译文件路径:[{}]", adapterType,translatePath);
        InputStreamReader reader = null;
        InputStream inputStream = null;
        try {
            File file = new File(translatePath);
            if (!file.exists()) {
                rmsLogService.info(null,"adapter[{}]翻译文件不存在",adapterType);
                return;
            }
            inputStream = new PathResource(translatePath).getInputStream();
            reader = new InputStreamReader(inputStream);
            Map<String, Map<String, String>> json = JsonUtils.getGson().fromJson(reader, new TypeToken<Map<String, Map<String, String>>>() {
            }.getType());
            String clone = Util.GSON.toJson(json);
            Map<String,Map<String,String>> translationDetail = Util.GSON.fromJson(clone,new TypeToken<Map<String, Map<String, String>>>() {
            }.getType());
            if (translationDetail == null) {
                throw new RMSException(ResultCode.FAILED.getCode(), "Get default translation fail");
            }
            Map<String,Map<String,String>> defaultTranslation = Util.GSON.fromJson(clone,new TypeToken<Map<String, Map<String, String>>>() {
            }.getType());
            commonSiteMemoryManager.saveTranslationDetail(translationDetail);
            commonSiteMemoryManager.saveDefaultTranslation(defaultTranslation);

        }catch (IOException e) {
            rmsLogService.error(null,"初始化adapter[{}]翻译IO异常，原因[{}]",adapterType,Util.getExceptionInfo(e));
            throw new RuntimeException(e);
        }catch (Exception e){
            rmsLogService.error(null,"初始化adapter[{}]翻译失败，原因[{}]",adapterType,Util.getExceptionInfo(e));
            throw new RuntimeException(e);
        }finally {
            try {
                if (reader != null) {
                    reader.close();
                }
            } catch (IOException e) {
                rmsLogService.error(null,"Adapter translation init reader close error");
            }
            try {
                if (inputStream != null) {
                    inputStream.close();
                }
            } catch (IOException e) {
                rmsLogService.error(null,"Adapter translation init io close error");
            }
        }
    }

    /**
     * 加载适配器翻译文件
     * @param inputStream 读取文件后的输入流
     * @param adapterType 适配器类型
     */
    @Override
    public void initAdapterTranslate(InputStream inputStream, String adapterType) {
        if(inputStream == null){
            rmsLogService.debug(null,"adapter[{}]初始化翻译失败,inputStream为空",adapterType);
            return;
        }
        rmsLogService.debug(null,"adapter[{}]准备初始化翻译",adapterType);
        InputStreamReader reader = null;
        try {
            reader = new InputStreamReader(inputStream);
            Map<String, Map<String, String>> json = JsonUtils.getGson().fromJson(reader, new TypeToken<Map<String, Map<String, String>>>() {
            }.getType());
            String clone = Util.GSON.toJson(json);
            Map<String,Map<String,String>> translationDetail = Util.GSON.fromJson(clone,new TypeToken<Map<String, Map<String, String>>>() {
            }.getType());
            if (translationDetail == null) {
                throw new RMSException(ResultCode.FAILED.getCode(), "Get default translation fail");
            }
            Map<String,Map<String,String>> defaultTranslation = Util.GSON.fromJson(clone,new TypeToken<Map<String, Map<String, String>>>() {
            }.getType());
            commonSiteMemoryManager.saveTranslationDetail(translationDetail);
            commonSiteMemoryManager.saveDefaultTranslation(defaultTranslation);

        } catch (Exception e){
            rmsLogService.error(null,"初始化adapter[{}]翻译失败，原因[{}]",adapterType,Util.getExceptionInfo(e));
            throw new RuntimeException(e);
        }finally {
            try {
                if (reader != null) {
                    reader.close();
                }
            } catch (IOException e) {
                rmsLogService.error(null,"Adapter translation init reader close error");
            }
            try {
                if (inputStream != null) {
                    inputStream.close();
                }
            } catch (IOException e) {
                rmsLogService.error(null,"Adapter translation init io close error");
            }
        }
    }

    public List<VehicleDetailDTO> getVehicleDetail(Integer siteId){
        List<VehicleDetailDTO> vehicleDetailDTOS = new ArrayList<>();
        try {
            List<Vehicle> dbVehicles = vehicleService.findVehicleBySiteId(siteId);
            CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
            Collection<LoadType> allLoadType = loadService.getAllLoadType(siteId);
            String userLanguage = UserThreadLocalManager.getUserLanguage();
            for(Vehicle vehicle : dbVehicles){
                String vehicleJson = Util.GSON.toJson(vehicle);
                Vehicle copyVehicle = Util.GSON.fromJson(vehicleJson, new TypeToken<Vehicle>() {
                }.getType());
                if(vehicle.getSiteId() == null || siteId.equals(vehicle.getSiteId())){
                    VehicleInfo vehicleInfo = commonSiteMemory.getVehicleInfoMap().get(vehicle.getId());
                    if (vehicleInfo != null){
                        List<Container> containers = vehicleInfo.getContainers();
                        for (Container container : containers){
                            String vehicleLoadType = container.getLoadType();
                            if (vehicleLoadType != null){
                                LoadType loadType = allLoadType.stream().filter(load -> vehicleLoadType.equals(load.getCode())).findFirst().orElse(null);
                                if(loadType != null){
                                    container.setLoadTypeName(loadType.getName());
                                }
                            }
                        }
                    }
                    String taskId = commonSiteMemory.getVehicleCurrentTaskId(vehicle.getVehicleCode(),vehicle.getVehicleModel());
                    VehicleWorkStatusDTO vehicleWorkStatusDTO = commonSiteMemory.getVehicleWorkStatus(vehicle.getVehicleCode(),vehicle.getVehicleModel());
                    VehicleDetailDTO vehicleDetailDTO = new VehicleDetailDTO();
                    vehicleDetailDTO.setSiteId(siteId);
                    vehicleDetailDTO.setVehicleCode(vehicle.getVehicleCode());
                    vehicleDetailDTO.setVehicleInfo(vehicleInfo);
                    vehicleDetailDTO.setVehicleWorkStatusDTO(vehicleWorkStatusDTO);
                    vehicleDetailDTO.setTaskId(taskId);
                    //vehicleDetailDTO.setVehicle(vehicle);
                    vehicleDetailDTO.setVehicleType(vehicle.getVehicleType());
                    vehicleDetailDTO.setVehicleModel(vehicle.getVehicleModel());
                    VehicleBaseInfo baseInfo = copyVehicle.getBaseInfo();
                    if (baseInfo != null){
                        Map<String, String> otherInfo = baseInfo.getOtherInfo();
                        String module = otherInfo.get("moduleInfo");
                        if (!StringUtils.isEmpty(module)){
                            List<ModuleInfo> ModuleInfos = Util.GSON.fromJson(module, new TypeToken<List<ModuleInfo>>() {
                            }.getType());
                            List<ModuleInfo> newInfos = new ArrayList<>();
                            ModuleInfo newInfo;
                            if(!CollectionUtils.isEmpty(ModuleInfos)){
                                for (ModuleInfo Info : ModuleInfos){
                                    newInfo = new ModuleInfo();
                                    newInfo.setId(Info.getId());
                                    newInfo.setName(i18nService.getValueFromI18nByLanguage(Info.getName(),userLanguage));
                                    newInfo.setSoftVersion(Info.getSoftVersion());
                                    newInfo.setType(Info.getType());
                                    newInfo.setHardwareVersion(Info.getHardwareVersion());
                                    newInfos.add(newInfo);
                                }
                                otherInfo.put("moduleInfo", Util.GSON.toJson(newInfos));
                                baseInfo.setOtherInfo(otherInfo);
                            }
                        }
                    }
                    vehicleDetailDTO.setVehicle(copyVehicle);
                    if (vehicle.getVehicleType() != null){
                        String translate = vehicleService.getVehicleTypeTranslate(vehicle.getSiteId(), vehicle.getVehicleType());
                        vehicleDetailDTO.setVehicleTypeName(translate);
                    }
                    if (vehicle.getVehicleModel() != null){
                        String translate = vehicleService.getVehicleModelTranslate(siteId,vehicle.getVehicleModel());
                        vehicleDetailDTO.setVehicleModelName(translate);
                    }

                    if (vehicle.getVehicleModel() != null){
                        String translate = vehicleService.getVehicleModelTranslate(siteId,vehicle.getVehicleModel());
                        vehicleDetailDTO.setVehicleModelName(translate);
                    }

                    VehicleModel supportVehicleModel = commonSiteMemory.getVehicleModel(vehicle.getVehicleModel());
                    if (null != supportVehicleModel) {
                        vehicleDetailDTO.setSupportLoadModels(supportVehicleModel.getSupportLoadModels());
                        vehicleDetailDTO.setSupportMapIds(supportVehicleModel.getSupportMapIds());
                    }
                    List<ResourceGroup> resourceGroups = resourceGroupService.getResourceGroupByCode(ParamType.VEHICLE.toString(),vehicle.getId(),siteId);
                    List<String> groupNames = resourceGroups.stream().map(ResourceGroup::getGroupName).collect(Collectors.toList());
                    vehicleDetailDTO.setGroupNames(groupNames);
                    vehicleDetailDTOS.add(vehicleDetailDTO);
                }
            }
            //未注册的小车
            Map<String, Vehicle> unRegisterVehicleMap = GlobalMemory.unRegisterVehicleMap;
            for(Map.Entry<String, Vehicle> vehicleEntry : unRegisterVehicleMap.entrySet()){
                Vehicle vehicle = vehicleEntry.getValue();
                if(vehicle.getSiteId() == null || siteId.equals(vehicle.getSiteId())){
                    VehicleInfo vehicleInfo = null;
                    if(vehicle.getId() != null){
                        vehicleInfo = GlobalMemory.unRegisterVehicleInfoMap.get(vehicle.getId());
                    }
                    VehicleDetailDTO vehicleDetailDTO = new VehicleDetailDTO();
                    vehicleDetailDTO.setSiteId(siteId);
                    vehicleDetailDTO.setVehicleCode(vehicle.getVehicleCode());
                    vehicleDetailDTO.setVehicleInfo(vehicleInfo);
                    vehicleDetailDTO.setVehicle(vehicle);
                    vehicleDetailDTO.setVehicleType(vehicle.getVehicleType());
                    vehicleDetailDTO.setVehicleModel(vehicle.getVehicleModel());
                    VehicleModel supportVehicleModel = commonSiteMemory.getVehicleModel(vehicle.getVehicleModel());
                    if (null != supportVehicleModel) {
                        vehicleDetailDTO.setSupportLoadModels(supportVehicleModel.getSupportLoadModels());
                        vehicleDetailDTO.setSupportMapIds(supportVehicleModel.getSupportMapIds());
                    }
                    vehicleDetailDTOS.add(vehicleDetailDTO);
                }
            }
        }catch (Exception e){
            rmsLogService.error(siteId,"查询小车接口异常:"+Util.getExceptionInfo(e));
        }

        return vehicleDetailDTOS;
    }

    public List<VehicleDetailDTO> getConnectingVehicles(Integer siteId){
        List<VehicleDetailDTO> vehicleDetailDTOS = new ArrayList<>();
        try {
            //连接中的小车
            List<String> unRegisterIp = GlobalMemory.unRegisterVehicleMap.values().stream().filter(vehicle -> !CollectionUtils.isEmpty(vehicle.getFindParams()) && !StringUtils.isEmpty(vehicle.getFindParams().get("ip"))).map(vehicle -> vehicle.getFindParams().get("ip")).collect(Collectors.toList());
            CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
            List<String> registerIp = commonSiteMemory.getVehicleMap().values().stream().filter(vehicle -> !CollectionUtils.isEmpty(vehicle.getFindParams()) && !StringUtils.isEmpty(vehicle.getFindParams().get("ip"))).map(vehicle -> vehicle.getFindParams().get("ip")).collect(Collectors.toList());
            Iterator<String> vehicleUniqueIds = GlobalMemory.connectingVehicleMap.keySet().iterator();
            while (vehicleUniqueIds.hasNext()){
                String vehicleUniqueId = vehicleUniqueIds.next();
                Vehicle vehicle = GlobalMemory.connectingVehicleMap.get(vehicleUniqueId);
                if(vehicle.getSiteId() == null || siteId.equals(vehicle.getSiteId())){
                    if(!CollectionUtils.isEmpty(vehicle.getFindParams()) && !StringUtils.isEmpty(vehicle.getFindParams().get("ip"))){
                        String ip = vehicle.getFindParams().get("ip");
                        if(unRegisterIp.contains(ip) || registerIp.contains(ip)){
                            vehicleUniqueIds.remove();
                            GlobalMemory.connectingVehicleMap.remove(vehicleUniqueId);
                            continue;
                        }
                    }
                    VehicleDetailDTO vehicleDetailDTO = new VehicleDetailDTO();
                    vehicleDetailDTO.setSiteId(siteId);
                    vehicleDetailDTO.setVehicleCode(vehicle.getVehicleCode());
                    vehicleDetailDTO.setVehicle(vehicle);
                    vehicleDetailDTO.setVehicleType(vehicle.getVehicleType());
                    vehicleDetailDTO.setVehicleModel(vehicle.getVehicleModel());
                    vehicleDetailDTOS.add(vehicleDetailDTO);
                }
            }
        }catch (Exception e){
            rmsLogService.error(siteId,"查询小车接口异常:"+Util.getExceptionInfo(e));
        }

        return vehicleDetailDTOS;
    }

    /**
     * 获取小车的详情
     *
     * @param siteId
     * @param vehicleCode
     * @param vehicleModel
     * @return
     */
    public VehicleDetailDTO getVehicleDetailByVehicleCode(Integer siteId, String vehicleCode, String vehicleModel){
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        String key = Util.createId(siteId,vehicleModel, vehicleCode);
        Map<String, Vehicle> vehicles = commonSiteMemory.getVehicleMap();
        String taskId = commonSiteMemory.getVehicleCurrentTaskId(vehicleCode,vehicleModel);
        Collection<LoadType> allLoadType = loadService.getAllLoadType(siteId);
        if (null != vehicles && vehicles.containsKey(key)) {
            Vehicle vehicle = vehicles.get(key);
            String vehicleJson = Util.GSON.toJson(vehicle);
            Vehicle copyVehicle = Util.GSON.fromJson(vehicleJson, new TypeToken<Vehicle>() {
            }.getType());
            VehicleInfo vehicleInfo = commonSiteMemory.getVehicleInfoMap().get(vehicle.getId());
            List<Container> containers = vehicleInfo.getContainers();
            for (Container container : containers){
                String vehicleLoadType = container.getLoadType();
                if (vehicleLoadType != null){
                    LoadType loadType = allLoadType.stream().filter(load -> vehicleLoadType.equals(load.getCode())).findFirst().orElse(null);
                    if(loadType != null){
                        container.setLoadTypeName(i18nService.getValueFromI18n(loadType.getName()));
                    }
                }
            }
            VehicleWorkStatusDTO vehicleWorkStatusDTO = commonSiteMemory.getVehicleWorkStatus(vehicle.getVehicleCode(),vehicle.getVehicleModel());
            VehicleDetailDTO vehicleDetailDTO = new VehicleDetailDTO();
            vehicleDetailDTO.setSiteId(siteId);
            vehicleDetailDTO.setVehicleCode(vehicle.getVehicleCode());
            vehicleDetailDTO.setVehicleInfo(vehicleInfo);
            vehicleDetailDTO.setVehicleWorkStatusDTO(vehicleWorkStatusDTO);
            vehicleDetailDTO.setVehicleType(vehicle.getVehicleType());
            vehicleDetailDTO.setVehicleModel(vehicle.getVehicleModel());
            vehicleDetailDTO.setTaskId(taskId);
            VehicleBaseInfo baseInfo = copyVehicle.getBaseInfo();
            if (baseInfo != null){
                Map<String, String> otherInfo = baseInfo.getOtherInfo();
                String module = otherInfo.get("moduleInfo");
                //rmsLogService.info(siteId, "小车[{}]模块信息[{}]",vehicleCode,module);
                if (!StringUtils.isEmpty(module)){
                    List<ModuleInfo> ModuleInfos = Util.GSON.fromJson(module, new TypeToken<List<ModuleInfo>>() {
                    }.getType());
                    List<ModuleInfo> newInfos = new ArrayList<>();
                    ModuleInfo newInfo;
                    if(!CollectionUtils.isEmpty(ModuleInfos)){
                        for (ModuleInfo Info : ModuleInfos){
                            newInfo = new ModuleInfo();
                            newInfo.setId(Info.getId());
                            newInfo.setName(i18nService.getValueFromI18n(Info.getName()));
                            newInfo.setSoftVersion(Info.getSoftVersion());
                            newInfo.setType(Info.getType());
                            newInfo.setHardwareVersion(Info.getHardwareVersion());
                            newInfos.add(newInfo);
                        }
                        otherInfo.put("moduleInfo", Util.GSON.toJson(newInfos));
                        baseInfo.setOtherInfo(otherInfo);
                    }
                }
            }
            vehicleDetailDTO.setVehicle(copyVehicle);
            if (vehicle.getVehicleType() != null){
                String translate = vehicleService.getVehicleTypeTranslate(vehicle.getSiteId(), vehicleDetailDTO.getVehicleType());
                vehicleDetailDTO.setVehicleTypeName(translate);
            }
            if (vehicle.getVehicleModel() != null){
                String translate = vehicleService.getVehicleModelTranslate(siteId,vehicle.getVehicleModel());
                vehicleDetailDTO.setVehicleModelName(translate);
            }
            VehicleModel supportVehicleModel = commonSiteMemory.getVehicleModel(vehicleModel);
            if (null != supportVehicleModel) {
                vehicleDetailDTO.setSupportLoadModels(supportVehicleModel.getSupportLoadModels());
                vehicleDetailDTO.setSupportMapIds(supportVehicleModel.getSupportMapIds());
            }
            return vehicleDetailDTO;
        }
        return null;
    }


    /**
     * 获取小车的详情
     *
     * @param siteId
     * @param vehicleCode
     * @return
     */
    public List<VehicleDetailDTO> getVehicleDetailByVehicleCode(Integer siteId, String vehicleCode){
        List<VehicleDetailDTO> vehicleDetailDTOS = new ArrayList<>();
        try {
            List<Vehicle> dbVehicles = vehicleService.findVehicleBySiteIdAndVehicleCode(siteId,vehicleCode);
            CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
            Collection<LoadType> allLoadType = loadService.getAllLoadType(siteId);
            String userLanguage = UserThreadLocalManager.getUserLanguage();
            for(Vehicle vehicle : dbVehicles){
                String vehicleJson = Util.GSON.toJson(vehicle);
                Vehicle copyVehicle = Util.GSON.fromJson(vehicleJson, new TypeToken<Vehicle>() {
                }.getType());
                if(vehicle.getSiteId() == null || siteId.equals(vehicle.getSiteId())){
                    VehicleInfo vehicleInfo = commonSiteMemory.getVehicleInfoMap().get(vehicle.getId());
                    if (vehicleInfo != null){
                        List<Container> containers = vehicleInfo.getContainers();
                        for (Container container : containers){
                            String vehicleLoadType = container.getLoadType();
                            if (vehicleLoadType != null){
                                LoadType loadType = allLoadType.stream().filter(load -> vehicleLoadType.equals(load.getCode())).findFirst().orElse(null);
                                if(loadType != null){
                                    container.setLoadTypeName(loadType.getName());
                                }
                            }
                        }
                    }
                    VehicleWorkStatusDTO vehicleWorkStatusDTO = commonSiteMemory.getVehicleWorkStatus(vehicle.getVehicleCode(),vehicle.getVehicleModel());
                    VehicleDetailDTO vehicleDetailDTO = new VehicleDetailDTO();
                    vehicleDetailDTO.setSiteId(siteId);
                    vehicleDetailDTO.setVehicleCode(vehicle.getVehicleCode());
                    vehicleDetailDTO.setVehicleInfo(vehicleInfo);
                    vehicleDetailDTO.setVehicleWorkStatusDTO(vehicleWorkStatusDTO);
                    //vehicleDetailDTO.setVehicle(vehicle);
                    vehicleDetailDTO.setVehicleType(vehicle.getVehicleType());
                    vehicleDetailDTO.setVehicleModel(vehicle.getVehicleModel());
                    VehicleBaseInfo baseInfo = copyVehicle.getBaseInfo();
                    if (baseInfo != null){
                        Map<String, String> otherInfo = baseInfo.getOtherInfo();
                        String module = otherInfo.get("moduleInfo");
                        if (!StringUtils.isEmpty(module)){
                            List<ModuleInfo> ModuleInfos = Util.GSON.fromJson(module, new TypeToken<List<ModuleInfo>>() {
                            }.getType());
                            List<ModuleInfo> newInfos = new ArrayList<>();
                            ModuleInfo newInfo;
                            for (ModuleInfo Info : ModuleInfos){
                                newInfo = new ModuleInfo();
                                newInfo.setId(Info.getId());
                                newInfo.setName(i18nService.getValueFromI18nByLanguage(Info.getName(),userLanguage));
                                newInfo.setSoftVersion(Info.getSoftVersion());
                                newInfo.setType(Info.getType());
                                newInfo.setHardwareVersion(Info.getHardwareVersion());
                                newInfos.add(newInfo);
                            }
                            otherInfo.put("moduleInfo", Util.GSON.toJson(newInfos));
                            baseInfo.setOtherInfo(otherInfo);
                        }
                    }
                    vehicleDetailDTO.setVehicle(copyVehicle);
                    if (vehicle.getVehicleType() != null){
                        String translate = vehicleService.getVehicleTypeTranslate(vehicle.getSiteId(), vehicle.getVehicleType());
                        vehicleDetailDTO.setVehicleTypeName(translate);
                    }
                    if (vehicle.getVehicleModel() != null){
                        String translate = vehicleService.getVehicleModelTranslate(siteId,vehicle.getVehicleModel());
                        vehicleDetailDTO.setVehicleModelName(translate);
                    }
                    List<ResourceGroup> resourceGroups = resourceGroupService.getResourceGroupByCode(ParamType.VEHICLE.toString(),vehicle.getId(),siteId);
                    List<String> groupNames = resourceGroups.stream().map(ResourceGroup::getGroupName).collect(Collectors.toList());
                    vehicleDetailDTO.setGroupNames(groupNames);
                    vehicleDetailDTOS.add(vehicleDetailDTO);
                }
            }
            //未注册的小车
            Map<String, Vehicle> unRegisterVehicleMap = GlobalMemory.unRegisterVehicleMap;
            for(Map.Entry<String, Vehicle> vehicleEntry : unRegisterVehicleMap.entrySet()){
                Vehicle vehicle = vehicleEntry.getValue();
                if(vehicle.getSiteId() == null || siteId.equals(vehicle.getSiteId())){
                    if(vehicleCode.equals(vehicle.getVehicleCode())){
                        VehicleInfo vehicleInfo = null;
                        if(vehicle.getId() != null){
                            vehicleInfo = GlobalMemory.unRegisterVehicleInfoMap.get(vehicle.getId());
                        }
                        VehicleDetailDTO vehicleDetailDTO = new VehicleDetailDTO();
                        vehicleDetailDTO.setSiteId(siteId);
                        vehicleDetailDTO.setVehicleCode(vehicle.getVehicleCode());
                        vehicleDetailDTO.setVehicleInfo(vehicleInfo);
                        vehicleDetailDTO.setVehicle(vehicle);
                        vehicleDetailDTO.setVehicleType(vehicle.getVehicleType());
                        vehicleDetailDTO.setVehicleModel(vehicle.getVehicleModel());
                        vehicleDetailDTOS.add(vehicleDetailDTO);
                    }
                }
            }
        }catch (Exception e){
            rmsLogService.error(siteId,"查询小车接口异常:"+Util.getExceptionInfo(e));
        }

        return vehicleDetailDTOS;
    }

    /**
     * 小车，载具信息校验
     * @param vehicleStatusDTO
     * @return
     */
    private ResultDTO checkVehicleStatusDTO(VehicleStatusDTO vehicleStatusDTO){
        ResultDTO resultDTO = new ResultDTO();
        if(vehicleStatusDTO.getVehicleCode() == null){
            resultDTO.setCode("-1");
            resultDTO.setMessage("vehicleCode not found");
            rmsLogService.trace(vehicleStatusDTO.getSiteId(),"小车未找到!");
            return resultDTO;
        }
        if(vehicleStatusDTO.getVehicleModel() == null){
            resultDTO.setCode("-1");
            resultDTO.setMessage("vehicleModel not found");
            rmsLogService.trace(vehicleStatusDTO.getSiteId(),"小车模型未找到!");
            return resultDTO;
        }
        if(vehicleStatusDTO.getMapId() == null){
            resultDTO.setCode("-1");
            resultDTO.setMessage("mapId not found");
            rmsLogService.trace(vehicleStatusDTO.getSiteId(),"小车定位不明确,未确定楼层!");
            return resultDTO;
        }
        Integer siteId = vehicleStatusDTO.getSiteId();
        if(siteId == null){
            resultDTO.setCode("-1");
            resultDTO.setMessage("vehicle ["+vehicleStatusDTO.getVehicleCode()+"] not register");
            rmsLogService.trace(vehicleStatusDTO.getSiteId(),"小车[{}]未注册!");
            return resultDTO;
        }
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        VehicleInfo vehicleInfo = commonSiteMemory.getVehicleInfoMap().get(Util.createId(vehicleStatusDTO.getSiteId(),vehicleStatusDTO.getVehicleModel(),vehicleStatusDTO.getVehicleCode()));
        if(vehicleInfo == null){
            resultDTO.setCode("-1");
            resultDTO.setMessage("vehicle ["+vehicleStatusDTO.getVehicleCode()+"] memory not found");
            rmsLogService.trace(vehicleStatusDTO.getSiteId(),"小车[{}]内存未找到!");
            return resultDTO;
        }
        return resultDTO;
    }
}
