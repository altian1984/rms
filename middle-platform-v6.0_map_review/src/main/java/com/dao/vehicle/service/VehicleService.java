package com.dao.vehicle.service;

import com.dao.alert.AlertCenterService;
import com.dao.alert.entity.AlertCenter;
import com.dao.alert.entity.AlertItemType;
import com.dao.alert.entity.AlertType;
import com.dao.alert.repository.AlertCenterRepository;
import com.dao.certificate.dto.LimitValidationDTO;
import com.dao.certificate.service.SystemInfoService;
import com.dao.charger.entity.ChargingStrategy;
import com.dao.common.BasicConstant;
import com.dao.common.ResultCode;
import com.dao.common.exception.RMSException;
import com.dao.common.log.RMSLogService;
import com.dao.dto.adapter.vehicle.AdapterTaskStatus;
import com.dao.dto.base.ResultDTO;
import com.dao.dto.msg.VehicleStatusDTO;
import com.dao.entity.error.ErrorLevel;
import com.dao.entity.geometry.GeoModel;
import com.dao.entity.load.Load;
import com.dao.entity.load.LoadSpecification;
import com.dao.entity.load.LoadType;
import com.dao.entity.model.VehicleModel;
import com.dao.entity.vehicle.*;
import com.dao.entity.vehicle.status.VehicleStatus;
import com.dao.external.V1.dto.VehicleDistanceDTO;
import com.dao.external.V1.dto.VehicleDistanceVO;
import com.dao.init.SpringContextUtil;
import com.dao.interceptor.UserThreadLocalManager;
import com.dao.common.annotation.LazyInjectOnce;
import com.dao.mapc.AStarShortestPath;
import com.dao.matrixMap.MatrixMapService;
import com.dao.matrixMap.dto.AStarPathDTO;
import com.dao.matrixMap.dto.CoordinateAngleDTO;
import com.dao.matrixMap.entity.Cell;
import com.dao.matrixMap.entity.Layout;
import com.dao.matrixMap.entity.MatrixMap;
import com.dao.matrixMap.entity.SysCell;
import com.dao.memory.CommonSiteMemory;
import com.dao.memory.CommonSiteMemoryManager;
import com.dao.memory.GlobalMemory;
import com.dao.message.MessagePub;
import com.dao.resource.service.TargetLocationLockService;
import com.dao.sso.entity.Site;
import com.dao.sso.service.SiteService;
import com.dao.sysaction.service.ActionParamService;
import com.dao.task.TaskPathService;
import com.dao.task.entity.VehicleTask;
import com.dao.traffic.PathActionTask;
import com.dao.traffic.TrafficGeometricService;
import com.dao.traffic.TrafficLockService;
import com.dao.traffic.TrafficTaskService;
import com.dao.translate.I18nService;
import com.dao.translate.MessageConstant;
import com.dao.util.*;
import com.dao.vehicle.VehicleCommandHandler;
import com.dao.vehicle.VehicleInterface;
import com.dao.vehicle.adapter.AdapterTaskDistributeHandler;
import com.dao.vehicle.adapter.AdapterVehicleService;
import com.dao.vehicle.adapter.SimulatorService;
import com.dao.vehicle.adapter.impl.AdapterCommonService;
import com.dao.vehicle.dto.*;
import com.dao.vehicle.entity.VehicleCommand;
import com.dao.vehicle.repository.*;
import com.dao.webhook.service.WebHookPushService;
import io.vertx.core.json.JsonObject;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
public class VehicleService {

    private RMSLogService rmsLogService;

    @Autowired
    void initLog(RMSLogService rmsLogService) {
        rmsLogService.setLog(log);
        this.rmsLogService = rmsLogService;
    }

    @Autowired
    private VehicleRepository        vehicleRepository;
    @Autowired
    private VehicleHistoryRepository vehicleHistoryRepository;

    @Autowired
    private VehicleInfoRepository vehicleInfoRepository;

    @Autowired
    private CommonSiteMemoryManager commonSiteMemoryManager;

    @Autowired
    private I18nService i18nService;

    @LazyInjectOnce
    private MatrixMapService matrixMapService;

    @LazyInjectOnce
    private TrafficLockService trafficLockService;

    @LazyInjectOnce
    private TrafficGeometricService trafficGeometricService;

    @LazyInjectOnce
    private TrafficTaskService trafficTaskService;

    @Autowired
    private VehicleModelRepository vehicleModelRepository;

    @Autowired
    private VehicleTypeRepository vehicleTypeRepository;

    @Autowired
    private AlertCenterRepository alertCenterRepository;

    @Autowired
    private SystemInfoService systemInfoService;

    @Autowired
    private MessagePub messagePub;

    @Autowired
    private AlertCenterService alertCenterService;

    @Autowired
    private SiteService siteService;

    @Autowired
    private AdapterVehicleService adapterVehicleService;

    @Autowired
    private WebHookPushService webHookPushService;

    @Autowired
    protected TaskPathService pathService;

    @Autowired
    private AdapterCommonService adapterCommonService;

    @Autowired
    private TargetLocationLockService targetLocationLockService;

    @Autowired
    private ActionParamService actionParamService;

    public VehicleInterface vehicleInter(Integer siteId, String adapterType) {
        VehicleInterface vehicleInterface = null;
        if (null != adapterType) {
            try {
                vehicleInterface = (VehicleInterface) SpringUtil.getBean(Constant.VEHICLE_TYPE + adapterType);
            } catch (Exception e) {
                rmsLogService.error(siteId, "当前未找到适配器[{}]任务实现类，尝试寻找通用实现类", adapterType);
            }
        }
        if (vehicleInterface == null) {
            vehicleInterface = adapterCommonService;
        }
        return vehicleInterface;
    }

    public void saveVehicleModel(Integer siteId, VehicleModelDTO model) {
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);

        if (model.getVehicleType() == null || commonSiteMemory.getVehicleType(model.getVehicleType()) == null) {
            throw new RMSException(ResultCode.FAILED.getCode(), "小车模型未选择小车类型或小车类型不存在!无法新建");
        }
        if (model.getAdapterType() != null && !GlobalMemory.adapterTypes.containsKey(model.getAdapterType())) {
            throw new RMSException(ResultCode.FAILED.getCode(), "小车模型适配器不存在!无法新建");
        }
        if (model.getDimension() == null) {
            throw new RMSException(ResultCode.FAILED.getCode(), "小车模型尺寸未定义!无法新建");
        }
        if (model.getContainerType() == null) {
            throw new RMSException(ResultCode.FAILED.getCode(), "小车模型车载容器未定义!无法新建");
        }
        if (model.getSupportLoadModels() != null) {
            for (String loadModelCode : model.getSupportLoadModels()) {
                LoadSpecification loadSpecification = commonSiteMemory.getLoadSpecification(loadModelCode);
                if (loadSpecification == null) {
                    throw new RMSException(ResultCode.FAILED.getCode(), "小车模型支持的载具规格[{}]不存在!", loadModelCode);
                }
                LoadType loadType = commonSiteMemory.getLoadType(loadSpecification.getLoadTypeCode());
                if (loadType == null) {
                    throw new RMSException(ResultCode.FAILED.getCode(), "小车模型支持的载具规格[{}]的载具类型[{}]不存在!",
                            loadModelCode, loadSpecification.getLoadTypeCode());
                }
            }
        }

        VehicleModel vehicleModel = new VehicleModel();
        BeanUtils.copyProperties(model, vehicleModel, BeanCopyPropertiesUtils.getNullPropertyNames(model));
        GeoModel geoModel = new GeoModel();
        geoModel.setDimension(model.getDimension());
        vehicleModel.setGeoModel(geoModel);
        vehicleModel.setDefaultStatus(false);
        vehicleModel.setSiteId(siteId);
        VehicleModel result = vehicleInter(siteId, vehicleModel.getAdapterType()).addVehicleModel(vehicleModel);
        if (result != null) {
            commonSiteMemory.saveVehicleModel(result);
        }
    }

    public List<VehicleModel> findAllVehicleModel(Integer siteId, List<String> vehicleModelCodes) {
        CommonSiteMemory          commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        Map<String, VehicleModel> vehicleModelMap  = commonSiteMemory.getAllVehicleModels();
        List<VehicleModel>        vehicleModels    = new ArrayList<>();
        for (VehicleModel vehicleModel : vehicleModelMap.values()) {
            //TODO AMR车辆模型先不允许添加
            if ("simulated_latent_amr".equals(vehicleModel.getCode())) {
                continue;
            }
            if (CollectionUtils.isEmpty(vehicleModelCodes) || vehicleModelCodes.contains(vehicleModel.getCode())) {
                VehicleModel clone       = Util.GSON.fromJson(Util.GSON.toJson(vehicleModel), VehicleModel.class);
                String       translation = getVehicleModelTranslate(siteId, vehicleModel.getCode());
                clone.setName(translation);
                actionParamService.translateActionTemplate(clone.getActionTemplate());
                vehicleModels.add(clone);
            }
        }
        return vehicleModels;
    }


    public List<VehicleModel> findAllVehicleModelByAdapterType(Integer siteId, String adapterType) {
        List<VehicleModel> vehicleModels = null;
        if (siteId != null) {
            CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
            vehicleModels = commonSiteMemory.getAllVehicleModels().values().stream().filter(vehicleModel -> (adapterType == null && (vehicleModel.getAdapterType() == null || BasicConstant.SIMULATOR.equals(vehicleModel.getAdapterType()))) || (adapterType != null && adapterType.equals(vehicleModel.getAdapterType()))).collect(Collectors.toList());
        } else {
            vehicleModels = vehicleModelRepository.findAllByAdapterType(adapterType);
        }
        List<VehicleModel> results = new ArrayList<>();
        if (!CollectionUtils.isEmpty(vehicleModels)) {
            for (VehicleModel vehicleModel : vehicleModels) {
                VehicleModel clone       = Util.GSON.fromJson(Util.GSON.toJson(vehicleModel), VehicleModel.class);
                String       translation = getVehicleModelTranslate(siteId, vehicleModel.getCode());
                clone.setName(translation);
                actionParamService.translateActionTemplate(clone.getActionTemplate());
                results.add(clone);
            }
        }
        return results;
    }

    public List<VehicleModel> findAllVehicleModelBySiteId(Integer siteId) {
        return vehicleModelRepository.findAllBySiteId(siteId);
    }

    public void deleteVehicleModel(Integer siteId, List<String> vehicleModelCodes) {
        if (CollectionUtils.isEmpty(vehicleModelCodes)) {
            return;
        }
        CommonSiteMemory   commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        List<VehicleModel> vehicleModels    = commonSiteMemory.getVehicleModels(vehicleModelCodes);
        for (VehicleModel vehicleModel : vehicleModels) {
            long count = commonSiteMemory.getVehicleMap().values().stream()
                    .filter(vehicle -> vehicleModel.getCode().equals(vehicle.getVehicleModel())).count();
            if (count > 0) {
                throw new RMSException(ResultCode.FAILED.getCode(), "当前存在使用[{}]模型的小车!无法删除", vehicleModel.getName());
            }
            if (vehicleModel.getDefaultStatus()) {
                throw new RMSException(ResultCode.FAILED.getCode(), "预置小车模型[{}]无法删除", vehicleModel.getName());
            }
        }

        vehicleModelRepository.deleteByCodeIn(vehicleModelCodes);
        vehicleModelCodes.forEach(item -> commonSiteMemory.vehicleModelMap.remove(item));
    }

    /**
     * 小车发现
     */
    public void findVehicle(VehicleFindDTO vehicleFindDTO) {
        boolean isSimulator = vehicleFindDTO.getIsSimulator() != null && vehicleFindDTO.getIsSimulator();
        if (vehicleFindDTO.getVehicleAdapter() == null && !isSimulator) {
            throw new RMSException(ResultCode.FAILED.getCode(), "未提供适配器类型!");
        }
        if ("simulated_latent_amr".equals(vehicleFindDTO.getVehicleStatusDTO().getVehicleModel())) {
            throw new RMSException(ResultCode.FAILED.getCode(), "AMR车型暂不支持添加!");
        }
        CommonSiteMemory commonSiteMemory = null;
        if (vehicleFindDTO.getSiteId() != null) {
            commonSiteMemory = commonSiteMemoryManager.getSiteMemory(vehicleFindDTO.getSiteId());
            Site site = siteService.querySiteBySiteId(vehicleFindDTO.getSiteId());
            if (site != null && site.getVirtualVehicleLimit() != null) {
                VehicleStatusDTO vehicleStatusDTO = vehicleFindDTO.getVehicleStatusDTO();
                long count = commonSiteMemory.getVehicleMap().values().stream()
                        .filter(v -> v.getSiteId().equals(vehicleFindDTO.getSiteId())
                                && (vehicleStatusDTO == null || !v.getVehicleCode().equals(vehicleStatusDTO.getVehicleCode())
                                || !v.getVehicleModel().equals(vehicleStatusDTO.getVehicleModel())
                                || !v.getVehicleType().equals(vehicleStatusDTO.getVehicleType()))).count();
                if (count + 1 > site.getVirtualVehicleLimit()) {
                    rmsLogService.debug(vehicleFindDTO.getSiteId(), "site小车已达最大数量!");
                    throw new RMSException(ResultCode.FAILED.getCode(), "site小车已达最大数量!");
                }
            }
        }

        if (isSimulator) {
            String adapterType = vehicleFindDTO.getVehicleAdapter();
            if (StringUtils.isEmpty(adapterType)) {
                adapterType = BasicConstant.SIMULATOR;
                vehicleFindDTO.setVehicleAdapter(adapterType);
            }
            VehicleStatusDTO vehicleStatusDTO = vehicleFindDTO.getVehicleStatusDTO();
            vehicleStatusDTO.setAdapterType(adapterType);
            if (vehicleStatusDTO.getVehicleCode() == null) {
                throw new RMSException(ResultCode.FAILED.getCode(), "添加模拟小车未提供小车id!");
            }
            vehicleStatusDTO.setSiteId(vehicleFindDTO.getSiteId());
            //todo 模拟车需要判断当前site是否开启了模拟器
            if (commonSiteMemory != null) {
                VehicleInfo cellVehicle = commonSiteMemory.getVehicleInfoByLocationId(vehicleStatusDTO.getLocationId());
                if (cellVehicle != null && !cellVehicle.getVehicleCode().equals(vehicleStatusDTO.getVehicleCode())) {
                    throw new RMSException(ResultCode.FAILED.getCode(), "当前点位" + vehicleStatusDTO.getLocationId() + "已存在小车" + cellVehicle.getId());
                }
            }
            if (vehicleFindDTO.getSiteId() != null) {
                Layout    layout = matrixMapService.getCachedActiveMapBySiteId(vehicleFindDTO.getSiteId());
                MatrixMap map    = matrixMapService.getMemoryMatrixMap(vehicleStatusDTO.getMapId());
                if (layout != null && map != null) {
                    Cell cell = MatrixMapUtil.getCellByMap(layout, map, null, vehicleStatusDTO.getLocationId());
                    if (null != cell) {
                        String cloneCell = Util.GSON.toJson(cell);
                        Cell   loginCell = Util.GSON.fromJson(cloneCell, Cell.class);
                        vehicleStatusDTO.setCurrentNaviId(loginCell.getNaviId());
                        vehicleStatusDTO.setX(loginCell.getNx());
                        vehicleStatusDTO.setY(loginCell.getNy());
                        if (vehicleStatusDTO.getAngle() == null) {
                            vehicleStatusDTO.setAngle(0);
                        }
                    }
                }
            }
        }
        String adapterType = vehicleFindDTO.getVehicleAdapter();
        if (isSimulator) {
            adapterType = BasicConstant.SIMULATOR;
        }
        SimulatorService simulatorService = adapterVehicleService.getSimulatorService(adapterType);
        simulatorService.vehicleLogin(vehicleFindDTO);
    }

    /**
     * 小车登陆
     *
     * @param vehicleStatusDTO
     */
    public ResultDTO vehicleLogin(VehicleStatusDTO vehicleStatusDTO) {
        //非举升状态
        ResultDTO resultDTO        = new ResultDTO();
        Integer   siteId           = vehicleStatusDTO.getSiteId();
        String    vehicleCode      = vehicleStatusDTO.getVehicleCode();
        String    vehicleAdapter   = vehicleStatusDTO.getAdapterType();
        String    vehicleModelCode = vehicleStatusDTO.getVehicleModel();
        if (vehicleAdapter == null || vehicleCode == null) {
            rmsLogService.debug(siteId, "小车[{}]登陆缺少必填字段!", vehicleCode);
            resultDTO.setCode("-1");
            resultDTO.setMessage("小车[" + vehicleCode + "]登陆缺少必填字段!");
            rmsLogService.warn(siteId, "小车[" + vehicleCode + "]登陆缺少必填字段!");
            return resultDTO;
        }
        if (!BasicConstant.SIMULATOR.equals(vehicleAdapter) && !GlobalMemory.adapterTypes.containsKey(vehicleAdapter)) {
            resultDTO.setCode("-1");
            resultDTO.setMessage("小车[" + vehicleCode + "]无法登陆,适配器未注册!");
            rmsLogService.warn(siteId, "小车[" + vehicleCode + "]无法登陆,适配器未注册!");
            return resultDTO;
        }
        String  key         = "VEHICLE_SAVE_LOCKER_" + vehicleAdapter + "_" + vehicleCode;
        boolean lockSuccess = ReentrantLockUtil.tryLock(key);
        rmsLogService.debug(null, "小车[{}]登陆，登陆小车信息[{}]!", vehicleStatusDTO.getVehicleCode(), Util.GSON.toJson(vehicleStatusDTO));
        if (lockSuccess) {
            //防止重复登录
            try {
                //查找
                String           id               = null;
                Vehicle          vehicle          = null;
                VehicleInfo      vehicleInfo      = null;
                CommonSiteMemory commonSiteMemory = null;
                if (siteId != null && vehicleModelCode != null) {
                    id = Util.createId(siteId, vehicleStatusDTO.getVehicleModel(), vehicleCode);
                    Optional<Vehicle> dbVehicle = vehicleRepository.findById(id);
                    if (dbVehicle.isPresent()) {
                        vehicle = dbVehicle.get();
                    }
                } else if (siteId != null) {
                    commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
                    for (VehicleModel vehicleModel : commonSiteMemory.getAllVehicleModels().values()) {
                        if ((BasicConstant.SIMULATOR.equals(vehicleAdapter) && StringUtils.isEmpty(vehicleModel.getAdapterType())) || (!BasicConstant.SIMULATOR.equals(vehicleAdapter) && vehicleAdapter.equals(vehicleModel.getAdapterType()))) {
                            String            vehicleId = Util.createId(siteId, vehicleStatusDTO.getVehicleModel(), vehicleCode);
                            Optional<Vehicle> dbVehicle = vehicleRepository.findById(vehicleId);
                            if (dbVehicle.isPresent()) {
                                vehicle = dbVehicle.get();
                                id = vehicleId;
                                break;
                            }
                        }
                    }
                } else if (vehicleModelCode != null) {
                    List<Vehicle> vehicles = vehicleRepository.findByVehicleCodeAndVehicleModel(vehicleCode, vehicleModelCode);
                    if (!CollectionUtils.isEmpty(vehicles)) {
                        vehicle = vehicles.get(0);
                        siteId = vehicle.getSiteId();
                        id = vehicle.getId();
                    }
                } else {
                    List<VehicleModel> vehicleModels = vehicleModelRepository.findAll();
                    vehicleModels.addAll(GlobalMemory.vehicleModelMap.values());
                    if (!CollectionUtils.isEmpty(vehicleModels)) {
                        for (VehicleModel vehicleModel : vehicleModels) {
                            if ((BasicConstant.SIMULATOR.equals(vehicleAdapter) && StringUtils.isEmpty(vehicleModel.getAdapterType())) || (!BasicConstant.SIMULATOR.equals(vehicleAdapter) && vehicleAdapter.equals(vehicleModel.getAdapterType()))) {
                                List<Vehicle> vehicles = vehicleRepository.findByVehicleCodeAndVehicleModel(vehicleCode, vehicleModel.getCode());
                                if (!CollectionUtils.isEmpty(vehicles)) {
                                    vehicle = vehicles.get(0);
                                    siteId = vehicle.getSiteId();
                                    id = vehicle.getId();
                                    break;
                                }
                            }
                        }
                    }
                }

                if (siteId != null) {
                    commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
                }

                if (vehicle == null && id != null) {
                    vehicle = commonSiteMemory.getVehicleMap().get(id);
                }
                if (vehicle == null) {
                    vehicle = new Vehicle();
                    if (id != null) {
                        vehicle.setId(id);
                    }
                    vehicle.setVehicleCode(vehicleCode);
                    vehicle.setVehicleType(vehicleStatusDTO.getVehicleType());
                    vehicle.setVehicleModel(vehicleStatusDTO.getVehicleModel());
                    vehicle.setIsSimulator(vehicleStatusDTO.getIsSimulator());
                    vehicle.setSiteId(siteId);
                    vehicle.setBrand(vehicleStatusDTO.getBrand());
                    vehicle.setFindType(vehicleStatusDTO.getFindType());
                    vehicle.setFindParams(vehicleStatusDTO.getFindParams());
                    vehicle.setAdapterType(vehicleAdapter);
                } else {
                    id = vehicle.getId();
                    siteId = vehicle.getSiteId();
                }
                if (vehicle.getVehicleModel() == null && vehicleStatusDTO.getVehicleModel() != null) {
                    vehicle.setVehicleModel(vehicleStatusDTO.getVehicleModel());
                }
                vehicle.setBaseInfo(vehicleStatusDTO.getBaseInfo());
                vehicle.setTimeStamp(vehicleStatusDTO.getUpdateTime());

                if (siteId != null) {
                    commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
                    if (id != null) {
                        vehicleInfo = commonSiteMemory.getVehicleInfoMap().get(id);
                        if (vehicleInfo == null) {
                            Optional<VehicleInfo> dbVehicleInfo = vehicleInfoRepository.findById(id);
                            if (dbVehicleInfo.isPresent()) {
                                vehicleInfo = dbVehicleInfo.get();
                            }
                        }
                    }
                }

                if (vehicleInfo == null) {
                    vehicleInfo = new VehicleInfo();
                }
                if (id != null) {
                    vehicleInfo.setId(id);
                }
                //vehicleInfo.setId(id);
                vehicleInfo.setVehicleCode(vehicleCode);
                vehicleInfo.setSiteId(siteId);
                vehicleInfo.setVehicleType(vehicle.getVehicleType());
                vehicleInfo.setVehicleModel(vehicle.getVehicleModel());
                vehicleInfo.setDirection(vehicleStatusDTO.getAngle());
                vehicleInfo.setBattery(vehicleStatusDTO.getBattery());
                vehicleInfo.setBatteryVoltage(vehicleStatusDTO.getBatteryVoltage());
                vehicleInfo.setBatteryTemperature(vehicleStatusDTO.getBatteryTemperature());
                vehicleInfo.setLoginNeedLock(vehicleStatusDTO.isLoginNeedLock());
                vehicleInfo.setActionProgressMap(null);

                Cell   cell   = null;
                Layout layout = null;
                String mapId  = null;
                if (vehicleStatusDTO.getMapId() != null) {
                    mapId = vehicleStatusDTO.getMapId();
                }
                if (mapId == null) {
                    mapId = vehicleInfo.getCurrentMapId();
                }
                MatrixMap matrixMap = matrixMapService.getMemoryMatrixMap(mapId);
                if (siteId == null && matrixMap != null) {
                    siteId = matrixMap.getSiteId();
                    commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
                }
                if (siteId != null) {
                    VehicleModel vehicleModel = commonSiteMemory.getVehicleModel(vehicle.getVehicleModel());
                    layout = matrixMapService.getCachedActiveMapBySiteId(siteId);
                    if (layout == null) {
                        rmsLogService.error(siteId, "小车[{}]登陆时当前未有激活地图或激活地图未加载!", vehicleCode);
                        resultDTO.setCode("-1");
                        resultDTO.setMessage("当前未有激活地图或激活地图未加载!");
                        return resultDTO;
                    }
                    if (vehicleModel != null && mapId != null) {
                        cell = layout.getNaviCellMap().get(vehicleStatusDTO.getCurrentNaviId() + "-" + mapId);
                    }
                    if (cell == null) {
                        Map<String, Cell> cells = new HashMap<>();
                        if (vehicleModel != null && vehicleModel.getSupportMapIds() != null) {
                            for (String supportMapId : vehicleModel.getSupportMapIds()) {
                                Cell c = layout.getNaviCellMap().get(vehicleStatusDTO.getCurrentNaviId() + "-" + supportMapId);
                                if (c != null) {
                                    cells.put(supportMapId, c);
                                }
                            }
                        }
                        if (CollectionUtils.isEmpty(cells)) {
                            rmsLogService.error(siteId, "小车[{}]当前点位[{}]不在地图范围内!", vehicle.getVehicleCode(), vehicleStatusDTO.getCurrentNaviId());
                        } else {
                            if (cells.size() == 1) {
                                for (Map.Entry<String, Cell> entry : cells.entrySet()) {
                                    mapId = entry.getKey();
                                    cell = entry.getValue();
                                    break;
                                }
                            } else {
                                rmsLogService.error(siteId, "小车[{}]当前点位[{}]在多个楼层存在数据!", vehicle.getVehicleCode(), vehicleStatusDTO.getCurrentNaviId());
                            }
                        }

                    }
                }
                if (cell != null) {
                    vehicleInfo.setCurrentMapId(mapId);
                    vehicleInfo.setAreaCode(cell.getAreaCode());
                    vehicleInfo.setCurrentNaviId(cell.getNaviId());
                    vehicleInfo.setCurrentLocationId(cell.getLocationId());
                    vehicleInfo.setX(cell.getX());
                    vehicleInfo.setY(cell.getY());
                    vehicleInfo.setNx(cell.getNx());
                    vehicleInfo.setNy(cell.getNy());
                } else {
                    vehicleInfo.setCurrentNaviId(vehicleStatusDTO.getCurrentNaviId());
                    vehicleInfo.setX(vehicleStatusDTO.getX());
                    vehicleInfo.setY(vehicleStatusDTO.getY());
                    if (matrixMap != null) {
                        //世界坐标转导航坐标
                        CoordinateAngleDTO point = new CoordinateAngleDTO(vehicleStatusDTO.getX().doubleValue(),
                                vehicleStatusDTO.getY().doubleValue(), 0D);
                        CoordinateAngleDTO naviPosition = CoordinateTransformUtil.getNaviFromWorldPosition(point, matrixMap);
                        vehicleInfo.setNx(naviPosition.getX().intValue());
                        vehicleInfo.setNy(naviPosition.getY().intValue());
                        vehicleInfo.setAreaCode(matrixMap.getAreaCode());
                    }
                }

                Map<String, String> findParams = vehicleStatusDTO.getFindParams();
                if (findParams != null) {
                    String ip = findParams.get("ip");
                    //String port = findParams.get("port");
                    if (!StringUtils.isEmpty(ip)) {
                        String old = Util.createId(vehicleAdapter, ip);
                        GlobalMemory.connectingVehicleMap.remove(old);
                    }
                }

                if (vehicle.getRegister() != null && vehicle.getRegister()) {
                    Site site = siteService.querySiteBySiteId(siteId);
                    if (site != null && site.getVirtualVehicleLimit() != null) {
                        Vehicle finalVehicle = vehicle;
                        Integer finalSiteId  = siteId;
                        long count = commonSiteMemory.getVehicleMap().values().stream()
                                .filter(v -> v.getSiteId().equals(finalSiteId)
                                        && (!v.getVehicleCode().equals(finalVehicle.getVehicleCode())
                                        || !v.getVehicleModel().equals(finalVehicle.getVehicleModel())
                                        || !v.getVehicleType().equals(finalVehicle.getVehicleType()))).count();
                        if (count + 1 > site.getVirtualVehicleLimit()) {
                            rmsLogService.debug(siteId, "site小车已达最大数量!", vehicleCode, vehicle.getVehicleType());
                            resultDTO.setCode("-1");
                            resultDTO.setMessage("site小车已达最大数量");
                            return resultDTO;
                        }
                    }
                    if (commonSiteMemory != null) {
                        VehicleType vehicleType = commonSiteMemory.getVehicleType(vehicle.getVehicleType());
                        if (vehicleType != null) {
                            rmsLogService.debug(siteId, "当前小车[{}]已注册!小车绑定类型[{}]!", vehicleCode, vehicle.getVehicleType());
                            VehicleModel  vehicleModel  = commonSiteMemory.getVehicleModel(vehicle.getVehicleModel());
                            ContainerType containerType = vehicleModel.getContainerType();
                            if (containerType != null && CollectionUtils.isEmpty(vehicleInfo.getContainers())) {
                                int             size       = containerType.getSize();
                                List<Container> containers = new ArrayList<>();
                                for (int i = 0; i < size; i++) {
                                    Container container = new Container();
                                    container.setContainerType(containerType.getCode());
                                    container.setIndex(i);
                                    containers.add(container);
                                }
                                vehicleInfo.setContainers(containers);
                            }
                            List<String> supportTypeCode = vehicleModel.getSupportLoadTypes();
                            if (!CollectionUtils.isEmpty(vehicleStatusDTO.getContainers())) {
                                List<Container> containers = vehicleInfo.getContainers();
                                for (Container container : vehicleStatusDTO.getContainers()) {
                                    Integer index = container.getIndex();
                                    if (index == null) {
                                        continue;
                                    }
                                    String loadUniqueId = container.getLoadUniqueId();
                                    if (loadUniqueId == null && container.getLoadCode() != null) {
                                        String loadId = container.getLoadCode();
                                        if (!CollectionUtils.isEmpty(supportTypeCode)) {
                                            for (String loadTypeCode : supportTypeCode) {
                                                String uniqueId = Util.createId(vehicleInfo.getSiteId(), loadTypeCode, loadId);
                                                Load   load     = commonSiteMemory.getLoadById(uniqueId);
                                                if (load != null) {
                                                    loadUniqueId = uniqueId;
                                                    load.setLocationId(vehicleInfo.getCurrentLocationId());
                                                    break;
                                                }
                                            }
                                        }
                                    }
                                    if (container.getLoadUniqueId() == null) {
                                        container.setLoadUniqueId(loadUniqueId);
                                    }
                                    containers.set(index, container);
                                }
                                vehicleInfo.setContainers(containers);
                            }
                            if (vehicleInfo.getCurrentMapId() != null) {
                                boolean flag = trafficLockService.vehicleLogin(vehicleInfo, vehicleModel);
                                if (!flag) {
                                    resultDTO.setCode("-1");
                                    resultDTO.setMessage("小车[" + vehicleCode + "]登陆锁格失败!当前点位上已有其他小车锁格!");
                                    rmsLogService.warn(siteId, "小车[{}]登陆锁格失败!当前点位上已有其他小车锁格!", vehicleCode);
                                    return resultDTO;
                                }
                                targetLocationLockService.forceLockTargetCellUsingVehicle(vehicleInfo.getCurrentLocationId(), vehicleInfo);
                                targetLocationLockService.unlockTargetCellPerVehicle(vehicleInfo);
                            }
                            commonSiteMemory.getVehicleMap().put(id, vehicle);
                            commonSiteMemory.getVehicleInfoMap().put(id, vehicleInfo);
                            vehicleRepository.save(vehicle);
                            vehicleInfoRepository.save(vehicleInfo);
                            SimulatorService simulatorService = adapterVehicleService.getSimulatorService(vehicleModel.getAdapterType(vehicle));
                            if (simulatorService != null) {
                                simulatorService.setVehicleSiteId(siteId, vehicleModel.getCode(), vehicleCode);
                                simulatorService.setVehicleMapId(siteId, mapId, vehicleModel.getCode(), vehicleCode);
                                simulatorService.setVehicleModel(siteId, vehicleModel.getCode(), vehicleCode);
                            }
                        } else {
                            rmsLogService.debug(siteId, "当前小车[{}]已注册!但未找到绑定的类型[{}],小车需要重新注册!", vehicleCode, vehicle.getVehicleType());
                            /*vehicle.setRegister(false);
                            vehicle.setDisabled(true);*/
                        }
                    }
                } else {
                    id = Util.createId(vehicleAdapter, vehicleCode);
                    vehicle.setId(id);
                    vehicleInfo.setId(id);
                    GlobalMemory.unRegisterVehicleMap.put(id, vehicle);
                    GlobalMemory.unRegisterVehicleInfoMap.put(id, vehicleInfo);
                    if (vehicleStatusDTO.getSiteId() != null && vehicleStatusDTO.getVehicleModel() != null && mapId != null) {
                        commonSiteMemory = commonSiteMemoryManager.getSiteMemory(vehicleStatusDTO.getSiteId());
                        VehicleRegisterDTO vehicleRegisterDTO = new VehicleRegisterDTO();
                        vehicleRegisterDTO.setVehicleUniqueIds(Arrays.asList(id));
                        vehicleRegisterDTO.setVehicleModel(vehicleStatusDTO.getVehicleModel());
                        vehicleRegisterDTO.setMapId(mapId);
                        rmsLogService.info(siteId, "当前小车可注册,注册信息[{}]", Util.GSON.toJson(vehicleRegisterDTO));
                        vehicleRegister(vehicleStatusDTO.getSiteId(), Arrays.asList(vehicleRegisterDTO));
                    } else {
                        resultDTO.setCode("-1");
                        resultDTO.setMessage("小车[" + vehicleCode + "]登陆出现异常,当前小车未注册!");
                        return resultDTO;
                    }
                }
                //小车重登陆清除车辆相关告警 小车自检
                if (commonSiteMemory != null) {
                    String currentTaskId = commonSiteMemory.getVehicleCurrentTaskId(vehicleCode, vehicle.getVehicleModel());
                    rmsLogService.info(siteId, "当前小车[{}]登录,清除告警信息", vehicleCode);
                    List<AlertCenter> alertList = commonSiteMemory.deleteVehicleAlertCenter(vehicleCode,
                            vehicle.getVehicleType(), vehicleStatusDTO.getVehicleModel(), currentTaskId, webHookPushService);
                    if (!CollectionUtils.isEmpty(alertList)) {
//                        alertCenterRepository.saveAll(alertList);
                        alertCenterRepository.deleteAll(alertList);
                    }
                }
                String currentTaskId = null;
                if (commonSiteMemory != null) {
                    currentTaskId = commonSiteMemory.getVehicleCurrentTaskId(vehicleCode, vehicle.getVehicleModel());
                    id = Util.createId(commonSiteMemory.getSiteId(), vehicle.getVehicleModel(), vehicleCode);
                }
                if (currentTaskId != null) {
                    VehicleTask vehicleTask = commonSiteMemory.getTaskFromExecute(currentTaskId);
                    if (vehicleTask == null) {
                        // 小车被任务锁住，但是任务不在执行队列中，告警
                        alertCenterService.recordAlertCenter(AlertType.VEHICLE_ALERT, ErrorLevel.WARN, null,
                                currentTaskId, vehicleInfo.getVehicleCode(), vehicleInfo.getVehicleType(),
                                vehicleInfo.getVehicleModel(), vehicleInfo.getSiteId(), "TASK_NOT_IN_EXECUTE",
                                MessageConstant.PLATFORM_wcsException_task_taskNotExist,
                                MessageConstant.PLATFORM_wcsException_task_taskNotExist, AlertItemType.SYSTEM, vehicleInfo.getVehicleCode());
                    }
                    boolean vehicleTaskStatus = trafficTaskService.checkVehicleTaskStatus(siteId, currentTaskId);
                    if (vehicleStatusDTO.getAdapterTaskStatus() == null || AdapterTaskStatus.NoTask.equals(vehicleStatusDTO.getAdapterTaskStatus())) {
                        vehicleTaskStatus = true;
                    }
                    rmsLogService.debug(commonSiteMemory.getSiteId(), "小车[{}][{}]登陆时存在任务[{}],"
                            + "查看当前小车任务状态[{}]!", vehicleAdapter, vehicleCode, currentTaskId, vehicleTaskStatus);
                    if (vehicleTaskStatus) {
                        if (vehicleTask != null && !StringUtils.isEmpty(vehicleTask.getSwitchTaskId())) {
                            //当前任务是从其他任务切换而来，看下那个任务还在不在任务池中
                            VehicleTask switchTask = commonSiteMemory.getTaskFromExecute(vehicleTask.getSwitchTaskId());
                            if (switchTask != null) {
                                PathActionTask pathActionTask = commonSiteMemory.getPathActionTaskByVehicle(vehicleCode, vehicle.getVehicleModel());
                                if (pathActionTask != null && pathActionTask.getTaskId().equals(switchTask.getTaskId())) {
                                    rmsLogService.debug(commonSiteMemory.getSiteId(), "小车登陆存在锁格切换任务[{}]!取消切换任务", switchTask.getTaskId());
                                    trafficLockService.cancelTask(siteId, id, switchTask.getTaskId(), true);
                                } else {
                                    PathActionTask task = new PathActionTask();
                                    task.setTaskId(switchTask.getTaskId());
                                    task.setVehicleUniqueId(id);
                                    task.setSiteId(switchTask.getSiteId());
                                    rmsLogService.debug(commonSiteMemory.getSiteId(), "小车登陆存在切换任务[{}]!取消切换任务", switchTask.getTaskId());
                                    trafficTaskService.taskCancelled(task);
                                }
                            }
                        }
                        trafficLockService.reExecuteTaskForLogin(siteId, id, currentTaskId);
                    } else {
                        PathActionTask pathActionTask = commonSiteMemory.getPathActionTaskByVehicle(vehicleCode, vehicle.getVehicleModel());
                        if (pathActionTask != null) {
                            rmsLogService.debug(commonSiteMemory.getSiteId(), "小车[{}][{}]登陆时更新锁格发送标记!",
                                    vehicleAdapter, vehicleCode, currentTaskId, vehicleTaskStatus);
                            pathActionTask.setSendForLogin(true);
                            commonSiteMemory.addPathActionTask(pathActionTask);
                        }
                    }
                } else {
                    //发送登录回复消息，
                    if (siteId != null) {
                        if (commonSiteMemory == null) {
                            commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
                        }
                        VehicleModel         vehicleModel         = commonSiteMemory.getVehicleModel(vehicleInfo.getVehicleModel());
                        VehicleStatusService vehicleStatusService = adapterVehicleService.getVehicleStatusService(vehicleModel.getAdapterType(vehicle));
                        if (vehicle.getIsHighTemperature()) {
                            vehicleStatusService.goIntoVehicleStatusError(siteId, vehicleStatusDTO.getVehicleCode(), vehicleInfo.getVehicleModel(), null, null);
                        } else {
                            vehicleStatusService.goIntoVehicleStatusIdle(vehicle.getSiteId(), vehicle.getVehicleCode(), vehicle.getVehicleModel());
                        }
                    }
                }
            } catch (Exception e) {
                resultDTO.setCode("-1");
                resultDTO.setMessage("小车[" + vehicleCode + "]登陆出现异常!");
                rmsLogService.errorOnly(siteId, e, "小车[{}]登录发生错误:{}", vehicleCode, Util.getExceptionInfo(e));
                return resultDTO;
            } finally {
                ReentrantLockUtil.unLock(key);
            }
        } else {
            rmsLogService.error(siteId, "小车[{}]登陆未能获取到同步锁!", vehicleCode);
            resultDTO.setCode("-1");
            resultDTO.setMessage("FIELD");
            return resultDTO;
        }
        resultDTO.setCode("1");
        resultDTO.setMessage("SUCCESS");
        return resultDTO;
    }

    /**
     * 小车注册
     *
     * @param siteId
     * @param vehicleRegisterDTOList
     */
    public List<VehicleRegisterResultDTO> vehicleRegister(Integer siteId, List<VehicleRegisterDTO> vehicleRegisterDTOList) {
        rmsLogService.debug(siteId, "收到注册小车信息{}!", Util.GSON.toJson(vehicleRegisterDTOList));
        CommonSiteMemory               commonSiteMemory             = commonSiteMemoryManager.getSiteMemory(siteId);
        List<VehicleRegisterResultDTO> vehicleRegisterResultDTOList = new ArrayList<>();
        if (!CollectionUtils.isEmpty(vehicleRegisterDTOList)) {
            Layout layout = matrixMapService.getCachedActiveMapBySiteId(siteId);
            if (layout == null || CollectionUtils.isEmpty(layout.getSysCellMap())) {
                throw new RMSException(ResultCode.FAILED.getCode(), "当前环境无法注册小车，环境未有激活地图或地图未画点位！");
            }
            for (VehicleRegisterDTO VehicleRegisterDTO : vehicleRegisterDTOList) {
                List<String> vehicleUniqueIds = VehicleRegisterDTO.getVehicleUniqueIds();
                if (!CollectionUtils.isEmpty(vehicleUniqueIds)) {
                    VehicleModel vehicleModel = commonSiteMemory.getVehicleModel(VehicleRegisterDTO.getVehicleModel());
                    if (vehicleModel == null) {
                        VehicleRegisterResultDTO vehicleRegisterResultDTO;
                        for (String vehicleUniqueId : vehicleUniqueIds) {
                            vehicleRegisterResultDTO = new VehicleRegisterResultDTO();
                            vehicleRegisterResultDTO.setVehicleUniqueId(vehicleUniqueId);
                            vehicleRegisterResultDTO.setRegisterResult(i18nService.getValueWithParamFromI18n(
                                    MessageConstant.PLATFORM_VEHICLE_REGISTER_FAIL_ADAPTERTYPEEMPTY, vehicleUniqueId, VehicleRegisterDTO.getVehicleModel()));
                            vehicleRegisterResultDTOList.add(vehicleRegisterResultDTO);
                        }
                        continue;
                    }
                    if (VehicleRegisterDTO.getMapId() == null) {
                        VehicleRegisterResultDTO vehicleRegisterResultDTO;
                        for (String vehicleUniqueId : vehicleUniqueIds) {
                            vehicleRegisterResultDTO = new VehicleRegisterResultDTO();
                            vehicleRegisterResultDTO.setVehicleUniqueId(vehicleUniqueId);
                            vehicleRegisterResultDTO.setRegisterResult(i18nService.getValueWithParamFromI18n(
                                    MessageConstant.PLATFORM_VEHICLE_REGISTER_FAIL_ADAPTERTYPEEMPTY, vehicleUniqueId, VehicleRegisterDTO.getVehicleModel()));
                            vehicleRegisterResultDTOList.add(vehicleRegisterResultDTO);
                        }
                        continue;
                    }
                    VehicleType vehicleType = commonSiteMemory.getVehicleType(vehicleModel.getVehicleType());
                    if (vehicleType == null) {
                        rmsLogService.debug(siteId, "小车[{}]注册类型[{}][{}]失败,当前内存没有该类型!",
                                Util.GSON.toJson(vehicleUniqueIds), vehicleModel.getCode(), vehicleModel.getVehicleType());
                        VehicleRegisterResultDTO vehicleRegisterResultDTO;
                        for (String vehicleUniqueId : vehicleUniqueIds) {
                            vehicleRegisterResultDTO = new VehicleRegisterResultDTO();
                            vehicleRegisterResultDTO.setVehicleUniqueId(vehicleUniqueId);
                            vehicleRegisterResultDTO.setVehicleType(vehicleModel.getVehicleType());
                            vehicleRegisterResultDTO.setVehicleModel(vehicleModel.getCode());
                            vehicleRegisterResultDTO.setRegisterResult(i18nService.getValueWithParamFromI18n(
                                    MessageConstant.PLATFORM_VEHICLE_REGISTER_FAIL_MEMORYEMPTY, vehicleUniqueId, vehicleModel.getVehicleType(), vehicleModel.getCode()));
                            vehicleRegisterResultDTOList.add(vehicleRegisterResultDTO);
                        }
                        continue;
                    }
                    VehicleRegisterResultDTO vehicleRegisterResultDTO;
                    for (String vehicleUniqueId : vehicleUniqueIds) {
                        vehicleRegisterResultDTO = new VehicleRegisterResultDTO();
                        vehicleRegisterResultDTO.setVehicleUniqueId(vehicleUniqueId);
                        vehicleRegisterResultDTO.setVehicleType(vehicleModel.getVehicleType());
                        vehicleRegisterResultDTO.setVehicleModel(vehicleModel.getCode());

                        rmsLogService.debug(siteId, "小车[{}]注册类型[{}]!", vehicleUniqueId, vehicleModel.getVehicleType());
                        Vehicle vehicle = GlobalMemory.unRegisterVehicleMap.get(vehicleUniqueId);
                        if (vehicle != null && vehicle.getRegister() != null && vehicle.getRegister()) {
                            vehicleRegisterResultDTO.setRegisterResult(i18nService.getValueWithParamFromI18n(
                                    MessageConstant.PLATFORM_VEHICLE_REGISTER_FAIL_VEHICLEEXISTENCE, vehicleUniqueId));
                            vehicleRegisterResultDTOList.add(vehicleRegisterResultDTO);
                            continue;
                        }
                        if (vehicle != null && (vehicle.getIsSimulator() == null || !vehicle.getIsSimulator())) {
                            //真车就要看下注册的适配器
                            String adapterType = vehicle.getAdapterType();
                            if (!vehicleModel.getAdapterType(vehicle).equals(adapterType)) {
                                vehicleRegisterResultDTO.setRegisterResult(i18nService.getValueWithParamFromI18n(
                                        MessageConstant.PLATFORM_VEHICLE_REGISTER_FAIL_VEHICLEMODENOTSUPPORTADAPTERTYPE, vehicleUniqueId, vehicleModel.getCode(), adapterType));
                                vehicleRegisterResultDTOList.add(vehicleRegisterResultDTO);
                                continue;
                            }
                        }
                        //验证加车的数量
                        LimitValidationDTO limitValidationDTO = null;
                        try {
                            limitValidationDTO = systemInfoService.checkLoginVehicle(siteId, vehicle);
                        } catch (Exception e) {
                            e.printStackTrace();
                        }
                        if (null != limitValidationDTO && !limitValidationDTO.isValid()) {
                            vehicleRegisterResultDTO.setRegisterResult(i18nService.getValueWithParamFromI18n(
                                    MessageConstant.PLATFORM_VEHICLE_REGISTER_FAIL_AUTHORIZATIONLIMIT, vehicleUniqueId));
                            throw new RMSException(ResultCode.FAILED.getCode(), limitValidationDTO.getMessage());
                        }
                        VehicleInfo info = GlobalMemory.unRegisterVehicleInfoMap.get(vehicleUniqueId);
                        if (vehicle != null && info != null) {
                            String      id          = Util.createId(siteId, vehicleModel.getCode(), vehicle.getVehicleCode());
                            VehicleInfo vehicleInfo = Util.GSON.fromJson(Util.GSON.toJson(info), VehicleInfo.class);
                            vehicleInfo.setId(id);
                            vehicleInfo.setSiteId(siteId);
                            vehicleInfo.setVehicleType(vehicleModel.getVehicleType());
                            vehicleInfo.setVehicleModel(vehicleModel.getCode());
                            String mapId = VehicleRegisterDTO.getMapId();
                            Cell   cell  = layout.getNaviCellMap().get(vehicleInfo.getCurrentNaviId() + "-" + mapId);
                            if (cell != null) {
                                vehicleInfo.setCurrentMapId(mapId);
                                vehicleInfo.setCurrentNaviId(cell.getNaviId());
                                vehicleInfo.setAreaCode(cell.getAreaCode());
                                vehicleInfo.setCurrentLocationId(cell.getLocationId());
                                vehicleInfo.setX(cell.getX());
                                vehicleInfo.setY(cell.getY());
                                vehicleInfo.setNx(cell.getNx());
                                vehicleInfo.setNy(cell.getNy());
                            } else {
                                vehicleInfo.setCurrentMapId(mapId);
                            }
                            ContainerType containerType = vehicleModel.getContainerType();
                            if (containerType != null) {
                                int size = containerType.getSize();
                                if (CollectionUtils.isEmpty(vehicleInfo.getContainers()) || vehicleInfo.getContainers().size() != size) {
                                    List<Container> containers = new ArrayList<>();
                                    for (int i = 0; i < size; i++) {
                                        Container container = new Container();
                                        container.setContainerType(containerType.getCode());
                                        container.setIndex(i);
                                        containers.add(container);
                                    }
                                    vehicleInfo.setContainers(containers);
                                }
                            }
                            if (cell != null) {
                                boolean flag = trafficLockService.vehicleLogin(vehicleInfo, vehicleModel);
                                if (!flag) {
                                    vehicleRegisterResultDTO.setRegisterResult(i18nService.getValueWithParamFromI18n(
                                            MessageConstant.PLATFORM_VEHICLE_REGISTER_FAIL_CELLHASLOCK, vehicleUniqueId));
                                    vehicleRegisterResultDTOList.add(vehicleRegisterResultDTO);
                                    continue;
                                }
                            }
                            vehicle.setSiteId(siteId);
                            vehicle.setId(id);
                            vehicle.setVehicleType(vehicleModel.getVehicleType());
                            vehicle.setVehicleModel(vehicleModel.getCode());
                            vehicle.setRegister(true);
                            vehicle.setVehicleModel(vehicleModel.getCode());
                            SimulatorService simulatorService = adapterVehicleService.getSimulatorService(vehicleModel.getAdapterType(vehicle));
                            if (simulatorService != null) {
                                simulatorService.setVehicleSiteId(siteId, vehicleModel.getCode(), vehicle.getVehicleCode());
                                simulatorService.setVehicleMapId(siteId, VehicleRegisterDTO.getMapId(), vehicleModel.getCode(), vehicle.getVehicleCode());
                                simulatorService.setVehicleModel(siteId, vehicle.getVehicleModel(), vehicle.getVehicleCode());
                            }
                            GlobalMemory.unRegisterVehicleMap.remove(vehicleUniqueId);
                            commonSiteMemory.getVehicleMap().put(id, vehicle);
                            GlobalMemory.unRegisterVehicleInfoMap.remove(vehicleUniqueId);
                            commonSiteMemory.getVehicleInfoMap().put(id, vehicleInfo);
                            VehicleStatusService vehicleStatusService = adapterVehicleService.getVehicleStatusService(vehicleModel.getAdapterType(vehicle));
                            if (cell != null) {
                                vehicleStatusService.goIntoVehicleStatusIdle(siteId, vehicle.getVehicleCode(), vehicle.getVehicleModel());
                                //vehicleLoginMaintain(siteId,vehicleCode);
                                targetLocationLockService.forceLockTargetCellUsingVehicle(vehicleInfo.getCurrentLocationId(), vehicleInfo);
                            } else {
                                vehicleStatusService.goIntoVehicleStatusConnecting(siteId, vehicle.getVehicleCode(), vehicle.getVehicleModel());
                            }
                            vehicleRepository.save(vehicle);
                            //删除注销历史里面的记录
                            vehicleHistoryRepository.deleteById(vehicle.getId());
                            vehicleInfoRepository.save(vehicleInfo);
                        }
                    }
                }
            }
        }
        return vehicleRegisterResultDTOList;
        /*if(!CollectionUtils.isEmpty(registerVehicles)){
            vehicleRepository.saveAll(registerVehicles.values());
            commonSiteMemory.batchSaveVehicle(registerVehicles);
        }*/
    }

    /**
     * 小车注销
     */
    public void vehicleLogout(Integer siteId, String vehicleModel, List<String> vehicleUniqueIds) {
        if (!CollectionUtils.isEmpty(vehicleUniqueIds)) {
            CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
            for (String vehicleUniqueId : vehicleUniqueIds) {
                String taskId = commonSiteMemory.getVehicleLockerKeyMap().get(vehicleUniqueId);
                if (taskId != null) {
                    commonSiteMemory.taskCancel(taskId, true);
                    //删除注销车相关任务告警
                    alertCenterService.deleteAlertCenter(AlertType.TASK_ALERT, null, null, taskId, null, commonSiteMemory);
                }
                try {
                    Optional<Vehicle> vehicleList = vehicleRepository.findById(vehicleUniqueId);
                    if (vehicleList.isPresent() || commonSiteMemory.getVehicleMap().containsKey(vehicleUniqueId)
                            || commonSiteMemory.getVehicleInfoMap().containsKey(vehicleUniqueId)) {
                        String  vehicleCode = null;
                        Vehicle vehicle     = vehicleList.orElse(null);
                        if (vehicle == null) {
                            vehicle = commonSiteMemory.getVehicleMap().get(vehicleUniqueId);
                        }
                        if (vehicle != null) {
                            vehicleCode = vehicle.getVehicleCode();
                            vehicleModel = vehicle.getVehicleModel();
                        }
                        if (vehicleCode == null) {
                            VehicleInfo vehicleInfo = commonSiteMemory.getVehicleInfoMap().get(vehicleUniqueId);
                            if (vehicleInfo != null) {
                                vehicleCode = vehicleInfo.getVehicleCode();
                                vehicleModel = vehicleInfo.getVehicleModel();
                            }
                        }
                        //todo 判断小车是否还在执行任务,如果有则不能够被移出
                        //todo 删除小车锁格
                        VehicleModel     model            = commonSiteMemory.getVehicleModel(vehicleModel);
                        if(model != null){
                            SimulatorService simulatorService = adapterVehicleService.getSimulatorService(model.getAdapterType(vehicle));
                            if (simulatorService != null) {
                                simulatorService.removeVehicle(siteId, vehicleModel, vehicleCode);
                            }
                        }

                        while (commonSiteMemory.getVehicleMap().get(vehicleUniqueId) != null) {
                            commonSiteMemory.getVehicleMap().remove(vehicleUniqueId);
                        }
                        while (commonSiteMemory.getVehicleInfoMap().get(vehicleUniqueId) != null) {
                            VehicleInfo vehicleInfo = commonSiteMemory.getVehicleInfoMap().remove(vehicleUniqueId);
                            if (vehicleInfo != null) {
                                trafficGeometricService.removeVehicle(siteId, vehicleInfo.getAreaCode(), vehicleUniqueId);
                                GlobalMemory.deleteVehicleInfoMap.put(vehicleUniqueId, vehicleInfo);
                            }
                        }
                        commonSiteMemory.removeFromVehicleWorkStatusMap(vehicleCode, vehicleModel);
                        targetLocationLockService.unlockTargetCellByVehicleUniqueId(siteId, vehicleUniqueId);
                        commonSiteMemory.unlockAreaByVehicle(vehicleUniqueId);
                        commonSiteMemory.removeVehicleTunnelLock(vehicleUniqueId);
                        commonSiteMemory.clearVehicleMarked(vehicleUniqueId);
                        vehicleRepository.deleteById(vehicleUniqueId);

                        //注销的车删除内存告警
                        //小车进入working状态清除 小车告警信息
                        AlertCenter alertCenter = commonSiteMemory.getAlertCenter(AlertType.VEHICLE_ALERT, vehicleCode, "", vehicle.getVehicleType());
                        if (null != alertCenter) {
                            alertCenter.setIsDismissed(true);
                            alertCenter.setUpdateTime(LocalDateTime.now());
                            alertCenter.setDismissedTime(LocalDateTime.now());
                            alertCenter.setDismissedUserName("system");
                            alertCenter.setUpdatedByUser("system");
                            alertCenterRepository.delete(alertCenter);
                            alertCenterService.deleteAlertCenter(AlertType.VEHICLE_ALERT, null, vehicleCode, "", vehicle.getVehicleType(), commonSiteMemory);
                        }

                        //保存到历史表
                        if (vehicle != null) {
                            VehicleHistory vehicleHistory = new VehicleHistory();
                            BeanUtils.copyProperties(vehicle, vehicleHistory);
                            vehicleHistoryRepository.save(vehicleHistory);
                        }
                        vehicleInfoRepository.deleteById(vehicleUniqueId);
                        if (vehicle == null) {
                            vehicle = new Vehicle();
                            vehicle.setSiteId(siteId);
                            vehicle.setId(vehicleUniqueId);
                            vehicle.setVehicleCode(vehicleCode);
                        }
                        messagePub.sendVehicleRemove(vehicle);
                    } else {
                        GlobalMemory.unRegisterVehicleMap.remove(vehicleUniqueId);
                        GlobalMemory.unRegisterVehicleInfoMap.remove(vehicleUniqueId);
                        GlobalMemory.connectingVehicleMap.remove(vehicleUniqueId);
                    }
                } catch (Exception e) {
                    rmsLogService.error(siteId, "移除小车[{}]出现异常[{}]", vehicleUniqueId, Util.getExceptionInfo(e));
                }
            }
        }
    }

    public List<Vehicle> getAllVehicle() {
        return vehicleRepository.findAll();
    }

    public List<Vehicle> findVehicleBySiteId(Integer siteId) {
        return vehicleRepository.findBySiteId(siteId);
    }

    public List<Vehicle> findVehicleBySiteIdAndVehicleCode(Integer siteId, String vehicleCode) {
        return vehicleRepository.findBySiteIdAndVehicleCode(siteId, vehicleCode);
    }

    public List<Vehicle> findVehicleByVehicleCodeAndVehicleModel(String vehicleCode, String vehicleModel) {
        return vehicleRepository.findByVehicleCodeAndVehicleModel(vehicleCode, vehicleModel);
    }

    public List<Vehicle> findVehicleBySiteIdAndVehicleModel(Integer siteId, String vehicleModel) {
        return vehicleRepository.findBySiteIdAndVehicleModel(siteId, vehicleModel);
    }

    public void saveVehicle(Vehicle vehicle) {
        vehicleRepository.save(vehicle);
    }


    public List<VehicleInfo> getVehicleInfoBySiteId(Integer siteId) {
        return vehicleInfoRepository.findBySiteId(siteId);
    }

    public List<VehicleInfo> getAllVehicleInfo() {
        return vehicleInfoRepository.findAll();
    }

    public void saveVehicleInfo(VehicleInfo vehicleInfo) {
        vehicleInfoRepository.save(vehicleInfo);
    }

    public void saveVehicleInfos(List<VehicleInfo> vehicleInfos) {
        vehicleInfoRepository.saveAll(vehicleInfos);
    }

    public void deleteVehicleInfoById(List<String> ids) {
        if (!CollectionUtils.isEmpty(ids)) {
            vehicleInfoRepository.deleteByIdIn(ids);
        }
    }

    public List<VehicleType> getAllVehicleType(Integer siteId, String vehicleType) {
        Map<String, VehicleType> vehicleTypeMap = new HashMap<>();
        vehicleTypeMap.putAll(GlobalMemory.vehicleTypeMap);
        vehicleTypeMap.putAll(commonSiteMemoryManager.getSiteMemory(siteId).getVehicleTypeMap());
        List<VehicleType> vehicleTypes = new ArrayList<>();
        for (VehicleType type : vehicleTypeMap.values()) {
            VehicleType clone = Util.GSON.fromJson(Util.GSON.toJson(type), VehicleType.class);
            if (StringUtils.isEmpty(vehicleType) || vehicleType.equals(clone.getCode())) {
                if (clone.getKey() != null) {
                    String translation = i18nService.getValueFromI18n(type.getKey());
                    clone.setName(translation);
                }
            }
            vehicleTypes.add(clone);
        }
        return vehicleTypes;
    }

    public VehicleType saveVehicleType(VehicleType vehicleType) {
        if (vehicleType.getCode() == null) {
            throw new RMSException(ResultCode.FAILED.getCode(), "车类型未提供code");
        }
        vehicleType.setId(Util.createId(vehicleType.getSiteId(), vehicleType.getCode()));
        VehicleType      result           = vehicleTypeRepository.save(vehicleType);
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(result.getSiteId());
        commonSiteMemory.addVehicleType(result);
        return result;
    }

    public void deleteVehicleType(Integer siteId, String code) {
        if (StringUtils.isEmpty(code)) {
            return;
        }
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        VehicleType      remove           = commonSiteMemory.getVehicleTypeMap().remove(code);
        if (remove != null) {
            vehicleTypeRepository.deleteById(remove.getId());
        }
    }


    /**
     * 小车进入维护状态，disabled = true，小车状态置为StandBy
     * 清空任务、充电桩、Pod绑定
     *
     * @param siteId
     * @param vehicleCode
     */
    public void maintain(Integer siteId, String vehicleCode, String vehicleModel, Boolean disabled) {
        String           id               = Util.createId(siteId, vehicleModel, vehicleCode);
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        Vehicle          vehicle          = commonSiteMemory.getVehicleMap().get(id);
        vehicle.setMaintain(disabled);


        vehicleRepository.save(vehicle);

        //LatentVehicleRealTimeDTO vehicleRealTimeDTO = latentSiteMemory.getVehicleRealTimeByvehicleCode(vehicleCode);
        //this.pushToMonitor(siteId, vehicleCode, vehicleRealTimeDTO.getCurrentCellId(), vehicleRealTimeDTO.getCurrentDirection(), vehicleRealTimeDTO.getPodId(), vehicleRealTimeDTO.getPodDirection());
    }


    /**
     * 小车设置是否自动充电
     *
     * @param siteId
     */
    public void autoCharge(Integer siteId, String vehicleCode, String vehicleModel, Boolean disabled) {
        String           id               = Util.createId(siteId, vehicleModel, vehicleCode);
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        Vehicle          vehicle          = commonSiteMemory.getVehicleMap().get(id);
        vehicle.setAutoCharge(disabled);
        vehicleRepository.save(vehicle);
    }

    /**
     * 小车状态统计
     *
     * @param siteId
     * @return
     */
    public VehicleStatusStatisticsDTO getVehicleStatusStatistics(Integer siteId) {
        CommonSiteMemory           commonSiteMemory           = commonSiteMemoryManager.getSiteMemory(siteId);
        List<Vehicle>              dbVehicles                 = findVehicleBySiteId(siteId);
        VehicleStatusStatisticsDTO vehicleStatusStatisticsDTO = new VehicleStatusStatisticsDTO();
        long                       idleSize                   = 0;
        long                       standbySize                = 0;
        long                       workingSize                = 0;
        long                       chargingSize               = 0;
        long                       errorSize                  = 0;
        long                       unReadySize                = 0;
        for (Vehicle vehicle : dbVehicles) {
            VehicleInfo          vehicleInfo          = commonSiteMemory.getVehicleInfoMap().get(vehicle.getId());
            VehicleWorkStatusDTO vehicleWorkStatusDTO = commonSiteMemory.getVehicleWorkStatus(vehicle.getVehicleCode(), vehicle.getVehicleModel());
            if (vehicleInfo == null || vehicleWorkStatusDTO == null || vehicleWorkStatusDTO.getVehicleStatus() == null) {
                unReadySize += 1;
            } else {
                VehicleStatus vehicleStatus = vehicleWorkStatusDTO.getVehicleStatus();
                if (VehicleStatus.Idle.equals(vehicleStatus)) {
                    idleSize += 1;
                } else if (VehicleStatus.StandBy.equals(vehicleStatus)) {
                    standbySize += 1;
                } else if (VehicleStatus.Charging.equals(vehicleStatus)) {
                    chargingSize += 1;
                } else if (VehicleStatus.Working.equals(vehicleStatus)) {
                    workingSize += 1;
                } else if (VehicleStatus.Error.equals(vehicleStatus)) {
                    errorSize += 1;
                } else {
                    unReadySize += 1;
                }
            }
        }
        vehicleStatusStatisticsDTO.setIdleSize(idleSize);
        vehicleStatusStatisticsDTO.setStandbySize(standbySize);
        vehicleStatusStatisticsDTO.setWorkingSize(workingSize);
        vehicleStatusStatisticsDTO.setChargingSize(chargingSize);
        vehicleStatusStatisticsDTO.setUnReadySize(unReadySize);
        vehicleStatusStatisticsDTO.setUnUseSize(errorSize);
        return vehicleStatusStatisticsDTO;
    }

    /**
     * 刷新可接受任务的充电agv
     *
     * @param commonSiteMemory
     */
    public List<VehicleInfo> refreshCanReceiveTaskAgv(CommonSiteMemory commonSiteMemory) {
        List<VehicleInfo>                 vehicleInfos            = new ArrayList<>();
        Map<String, VehicleWorkStatusDTO> vehicleWorkStatusDTOMap = commonSiteMemory.getVehicleWorkStatusMap();
        if (CollectionUtils.isEmpty(vehicleWorkStatusDTOMap)) {
            return new ArrayList<>(1);
        }
        boolean          agvDisable;
        Iterator<String> iter = vehicleWorkStatusDTOMap.keySet().iterator();
        while (iter.hasNext()) {
            String               vehicleUniqueId      = iter.next();
            VehicleWorkStatusDTO vehicleWorkStatusDTO = vehicleWorkStatusDTOMap.get(vehicleUniqueId);
            Vehicle              vehicle              = commonSiteMemory.getVehicleMap().get(vehicleUniqueId);
            VehicleInfo          vehicleInfo          = commonSiteMemory.getVehicleInfoMap().get(vehicleUniqueId);
//            agvDisable = !(vehicle.getMaintain() == null || !vehicle.getMaintain() || vehicle.getAutoChooseVehicle() == null || !vehicle.getAutoChooseVehicle());
            agvDisable = !(vehicle.getMaintain() == null || !vehicle.getMaintain());
            if (agvDisable) {
                //小车在维护状态，不会被分车
                continue;
            }
            if (vehicleWorkStatusDTO.getVehicleStatus() != null && VehicleStatus.Charging.equals(vehicleWorkStatusDTO.getVehicleStatus())) {
                //从内存获取当前充电车辆使用的充电策略
                ChargingStrategy chargingStrategy = null;
                //if(vehicleInfo.getBattery() != null && vehicleInfo.getBattery() > chargingStrategy.getRobotCancelChargerAndReceiveTaskBattery())
            }
        }
        /*for (VehicleWorkStatusDTO vehicleWorkStatusDTO : agvRealTimes) {
            agvWorkStatus = latentSiteMemory.getAgvWorkStatus(agvRealTimeDTO.getRobotId());
            if (agvWorkStatus == null) {
                continue;
            }
            agvDisable = !(agvWorkStatus.getDisabled() == null || !agvWorkStatus.getDisabled() || agvWorkStatus.getManualMode() == null || !agvWorkStatus.getManualMode());
            if (agvDisable) {
                //小车在维护状态，不会被分车
                continue;
            }
            agvRealTimeMap.put(agvRealTimeDTO.getRobotId(), agvRealTimeDTO);
        }
        //获取所有充电状态的agv
        List<String> agvIds = getAgvRealTimeByAgvStatus(siteId, Collections.singletonList(AGVStatus.Charging));
        *//*if (CollectionUtils.isEmpty(agvIds)) {
            return new ArrayList<>(1);
        }*//*
        //获取电量大于可接任务电量,满足最短充电时间
        List<AGVHardware> agvHardwareList = agvHardwareService.findAllBysiteIdAndRobotIdIn(siteId, agvIds);
        ChargingStrategy chargingStrategy = chargingStrategyService.getChargingStrategyBysiteIdAndType(siteId, ChargingStrategyType.Normal, RobotType.LatentLifting);
        //条件需满足最短充电时间和可接任务电量,返回电量最高的一个
        if (CollectionUtils.isEmpty(agvHardwareList)) {
            agvHardwareList = agvHardwareList.stream().filter(item -> (item.getBattery() > chargingStrategy.getRobotCancelChargerAndReceiveTaskBattery() && agvChargeService.agvChargerMinTime(siteId, item.getRobotId(), latentSiteMemory))).sorted((o1, o2) -> {
                Integer battery1 = o1.getBattery();
                Integer battery2 = o2.getBattery();
                if (battery1 == null) {
                    return 1;
                }
                if (battery2 == null) {
                    return -1;
                }
                return battery2 - battery1;
            }).collect(Collectors.toList());

        *//*if (CollectionUtils.isEmpty(agvHardwareList)) {
            return new ArrayList<>(1);
        }*//*

            LatentAgvRealTimeDTO agvRealTimeDTO;
            for (AGVHardware agvHardware : agvHardwareList) {
                agvRealTimeDTO = agvRealTimeMap.get(agvHardware.getRobotId());
                if (agvRealTimeDTO == null) {
                    continue;
                }
                agvRealTimeDTOList.add(agvRealTimeDTO);
            }
        }
        canReceiveTaskChargerAgvMap.put(siteId, agvRealTimeDTOList);*/
        return vehicleInfos;
    }

    /**
     * 发送小车命令
     *
     * @param vehicleCommandDTO
     */
    public void sendVehicleCommand(VehicleCommandDTO vehicleCommandDTO) {
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(vehicleCommandDTO.getSiteId());
        VehicleModel     vehicleModel     = commonSiteMemory.getVehicleModel(vehicleCommandDTO.getVehicleModel());
        if (vehicleModel != null) {
            Vehicle vehicle   = commonSiteMemory.getVehicleByVehicleCode(vehicleCommandDTO.getVehicleCode(), vehicleCommandDTO.getVehicleModel());
            String  className = Constant.VEHICLE_COMMAND + vehicleModel.getAdapterType(vehicle);
            if (null != className) {
                VehicleCommandHandler vehicleCommandBean = SpringContextUtil.getVehicleCommandBean(className);
                if (null != vehicleCommandBean) {
                    VehicleCommand vehicleCommand = new VehicleCommand();
                    vehicleCommand.setCommandCode(vehicleCommandDTO.getCommandCode());
                    vehicleCommand.setVehicleCode(vehicleCommandDTO.getVehicleCode());
                    vehicleCommand.setCommandParameter(vehicleCommandDTO.getCommandParameter());
                    vehicleCommand.setRawCommandHex(vehicleCommandDTO.getRawCommandHex());
                    vehicleCommand.setClusterIndex(vehicleCommandDTO.getClusterIndex());
                    vehicleCommand.setMsgId(vehicleCommandDTO.getMsgId());
                    vehicleCommand.setToken(vehicleCommandDTO.getToken());
                    vehicleCommand.setMsgType(vehicleCommandDTO.getMsgType());
                    vehicleCommand.setSiteId(vehicleCommandDTO.getSiteId());
                    String     json    = Util.GSON.toJson(vehicleCommand);
                    JsonObject payload = new JsonObject(json);
                    vehicleCommandBean.handleVehicleCommand(payload);
                }
            }
        }

    }

    /**
     * 发送小车即时动作
     *
     * @param vehicleInstantActionDTO
     */
    public void sendVehicleInstantAction(VehicleInstantActionDTO vehicleInstantActionDTO) {
        String vehicleCode  = vehicleInstantActionDTO.getVehicleCode();
        String vehicleModel = vehicleInstantActionDTO.getVehicleModel();
        if (vehicleCode == null) {
            throw new RMSException(ResultCode.FAILED.getCode(), "发送小车命令没有给小车id");
        }
        if (vehicleModel == null) {
            throw new RMSException(ResultCode.FAILED.getCode(), "发送小车命令没有该规格[{}]的小车", vehicleModel);
        }
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(vehicleInstantActionDTO.getSiteId());
        VehicleModel     model            = commonSiteMemory.getVehicleModel(vehicleModel);
        Vehicle          vehicle          = commonSiteMemory.getVehicleByVehicleCode(vehicleCode, vehicleModel);
        String           className        = Constant.VEHICLE_COMMAND + model.getAdapterType(vehicle);
        if (null != className) {
            VehicleCommandHandler vehicleCommandBean = SpringContextUtil.getVehicleCommandBean(className);
            if (null != vehicleCommandBean) {
                vehicleCommandBean.handleVehicleInstantAction(vehicleInstantActionDTO);
            }
        }
    }

    public Map<String, String> findAllAdapter() {
        Map<String, String> adapters = new HashMap<>();
        for (Map.Entry<String, String> adapter : GlobalMemory.adapterTypes.entrySet()) {
            String adapterValue = i18nService.getValueFromI18n(adapter.getValue());
            adapters.put(adapter.getKey(), adapterValue);
        }
        return adapters;
    }

    public String getVehicleModelTranslate(Integer siteId, String vehicleModel) {
        String translation = null;
        if (siteId != null && vehicleModel != null) {
            CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
            VehicleModel     model            = commonSiteMemory.getVehicleModel(vehicleModel);
            if (model != null) {
                if (model.getKey() != null) {
                    translation = i18nService.getValueFromI18n(model.getKey());
                } else {
                    translation = model.getName();
                }
            }
        }
        if (translation == null) {
            translation = vehicleModel;
        }
        return translation;
    }

    public String getVehicleTypeTranslate(Integer siteId, String vehicleTypeCode) {
        String language = UserThreadLocalManager.getUserLanguage();
        return getVehicleTypeTranslate(siteId, vehicleTypeCode, language);
    }

    public String getVehicleTypeTranslate(Integer siteId, String vehicleTypeCode, String language) {
        String translation = null;
        if (siteId != null && vehicleTypeCode != null) {
            CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
            VehicleType      type             = commonSiteMemory.getVehicleType(vehicleTypeCode);
            if (type != null) {
                if (type.getKey() != null) {
                    translation = i18nService.getValueFromI18nByLanguage(type.getKey(), language);
                } else {
                    translation = type.getName();
                }
            }
        }
        if (translation == null) {
            translation = vehicleTypeCode;
        }
        return translation;
    }

    /**
     * 保存小车型号
     * @param siteId
     * @param vehicleModelDTO
     */
//    public void updateVehicleModel(Integer siteId, VehicleModelDTO vehicleModelDTO) {
//        CommonSiteMemory siteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
//        List<String> vehicleUniqueIds = vehicleModelDTO.getVehicleUniqueIds();
//        String vehicleModel = vehicleModelDTO.getVehicleModel();
//        if (CollectionUtils.isEmpty(vehicleUniqueIds)){
//            rmsLogService.debug(siteId,"小车唯一id为空");
//            return;
//        }
//        List<Vehicle> updateVehicle = new ArrayList<>();
//        for (String vehicleUniqueId : vehicleUniqueIds){
//            Vehicle vehicle = GlobalMemory.vehicleMap.get(vehicleUniqueId);
//            vehicle.setVehicleModel(vehicleModel);
//            GlobalMemory.vehicleMap.put(vehicleUniqueId, vehicle);
//            updateVehicle.add(vehicle);
//        }
//        vehicleRepository.saveAll(updateVehicle);
//    }

//    public void updateVehicleSupportLoad(VehicleRegisterDTO vehicleRegisterDTO){
//        if(!CollectionUtils.isEmpty(vehicleRegisterDTO.getIds())){
//            for(String id : vehicleRegisterDTO.getIds()){
//                Vehicle vehicle = GlobalMemory.vehicleMap.get(id);
//                if(vehicle == null){
//                    vehicle = vehicleRepository.findById(id).orElse(null);
//                }
//                if(vehicle != null){
//                    vehicle.setSupportLoadModels(vehicleRegisterDTO.getSupportLoadModels());
//                    vehicleRepository.save(vehicle);
//                    rmsLogService.debug(vehicle.getSiteId(),"替换小车[{}]支持的载具类型{}",vehicle.getVehicleCode(),Util.GSON.toJson(vehicleRegisterDTO.getSupportLoadModels()));
//                }
//            }
//        }
//    }

    /**
     * 小车暂时不用移出地图
     */
    public void vehicleRemoveFromMap(Integer siteId, String vehicleUniqueId) {
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        try {
            Optional<Vehicle> vehicleList = vehicleRepository.findById(vehicleUniqueId);
            if (vehicleList.isPresent()) {
                String      areaCode     = null;
                VehicleInfo vehicleInfo1 = commonSiteMemory.getVehicleInfoMap().get(vehicleUniqueId);
                if (null != vehicleInfo1) {
                    areaCode = vehicleInfo1.getAreaCode();
                }
                Vehicle vehicle = vehicleList.get();
                //todo 判断小车是否还在执行任务,如果有则不能够被移出
                //todo 删除小车锁格
                VehicleModel     vehicleModel     = commonSiteMemory.getVehicleModel(vehicle.getVehicleModel());
                SimulatorService simulatorService = adapterVehicleService.getSimulatorService(vehicleModel.getAdapterType(vehicle));
                if (simulatorService != null) {
                    simulatorService.removeVehicle(siteId, vehicleModel.getCode(), vehicleUniqueId);
                }
                while (commonSiteMemory.getVehicleMap().get(vehicleUniqueId) != null) {
                    commonSiteMemory.getVehicleMap().remove(vehicleUniqueId);
                }
                while (commonSiteMemory.getVehicleInfoMap().get(vehicleUniqueId) != null) {
                    VehicleInfo vehicleInfo = commonSiteMemory.getVehicleInfoMap().remove(vehicleUniqueId);
                    if (vehicleInfo != null) {
                        trafficGeometricService.removeVehicle(siteId, vehicleInfo.getAreaCode(), vehicleUniqueId);
                    }
                }
                commonSiteMemory.removeFromVehicleWorkStatusMap(vehicle.getVehicleCode(), vehicle.getVehicleModel());
                targetLocationLockService.unlockTargetCellByVehicleUniqueId(siteId, vehicleUniqueId);
                commonSiteMemory.unlockAreaByVehicle(vehicleUniqueId);
                commonSiteMemory.removeVehicleTunnelLock(vehicleUniqueId);
                commonSiteMemory.clearVehicleMarked(vehicleUniqueId);
                trafficGeometricService.removeVehicle(siteId, areaCode, vehicleUniqueId);

                AdapterTaskDistributeHandler.removeVehicleComputationVerticle(siteId, vehicleUniqueId);
            }
        } catch (Exception e) {
            rmsLogService.error(siteId, "移除小车[{}]出现异常[{}]", vehicleUniqueId, Util.getExceptionInfo(e));
        }
    }

    /**
     * 查询当前小车到目标位置距离
     *
     * @param vehicleDistanceDTO
     * @param siteId
     * @return
     */
    public List<VehicleDistanceVO> getDistance(VehicleDistanceDTO vehicleDistanceDTO, Integer siteId) {
        List<String> vehicleCodes = vehicleDistanceDTO.getVehicleCodes();
        String       vehicleType  = vehicleDistanceDTO.getVehicleType();
        String       locationId   = vehicleDistanceDTO.getLocationId();
        if (vehicleCodes == null || CollectionUtils.isEmpty(vehicleCodes)) {
            return null;
        }
        Map<String, VehicleDistanceVO> vehicleDistanceMap = new HashMap<>();
        for (String vehicleCode : vehicleCodes) {
            VehicleDistanceVO vehicleDistance = new VehicleDistanceVO();
            vehicleDistance.setDistance(-1.0);
            vehicleDistance.setVehicleCode(vehicleCode);
            vehicleDistance.setLocationId(locationId);
            vehicleDistanceMap.put(vehicleCode, vehicleDistance);
        }

        if (StringUtils.isEmpty(vehicleType) || StringUtils.isEmpty(locationId)) {
            return new ArrayList<>(vehicleDistanceMap.values());
        }
        Layout layout = matrixMapService.getCachedActiveMapBySiteId(siteId);
        if (null == layout) {
            return new ArrayList<>(vehicleDistanceMap.values());
        }
        SysCell cell = layout.getSysCellMap().get(locationId);
        ;
        if (cell == null) {
            return new ArrayList<>(vehicleDistanceMap.values());
        }
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        for (String vehicleCode : vehicleCodes) {
            try {
                VehicleInfo vehicleInfo = commonSiteMemory.getVehicleInfoMap().values().stream()
                        .filter(item -> vehicleType.equals(item.getVehicleType())
                                && vehicleCode.equals(item.getVehicleCode()) && siteId.equals(item.getSiteId()))
                        .findFirst().orElse(null);
                if (vehicleInfo == null) {
                    continue;
                }
                MatrixMap matrixMap = matrixMapService.getMemoryMatrixMap(vehicleInfo.getCurrentMapId());
                if (matrixMap == null) {
                    continue;
                }
                AStarShortestPath starShortestPath = pathService.getEmptyAStarShortestPath(matrixMap,
                        vehicleInfo, vehicleInfo.getDirection(), null, vehicleInfo.getCurrentLocationId(),
                        cell.getLocationId(), "DEFAULT", null, false, null);
                AStarPathDTO aStarPathDTO = pathService.getDrivePath(matrixMap, null,
                        vehicleInfo.getCurrentLocationId(), cell.getLocationId(), starShortestPath, null,
                        vehicleCode, null, vehicleInfo, null, false,
                        vehicleInfo.getDirection(), null);
                if (null == aStarPathDTO || CollectionUtils.isEmpty(aStarPathDTO.getPathLocationIds())) {
                    continue;
                }
                double distance = 0;
                //计算距离
                if (CollectionUtils.isEmpty(aStarPathDTO.getRelations())) {
                    distance = Util.getPathDistance(aStarPathDTO.getRelations());
                }
                VehicleDistanceVO vehicleDistance = vehicleDistanceMap.get(vehicleCode);
                vehicleDistance.setDistance(distance);
            } catch (Exception e) {
                e.printStackTrace();
                rmsLogService.error(siteId, e, "查询当前小车到目标位置距离报错：vehicleCode[{}], vehicleType[{}], "
                        + "locationId[{}],", vehicleCode, vehicleType, locationId);
            }
        }
        return new ArrayList<>(vehicleDistanceMap.values());
    }

    /**
     * 查询注册的车辆历史
     *
     * @param siteId
     * @return
     */
    public List<VehicleHistory> getAllHistoryVehicles(Integer siteId) {
        return vehicleHistoryRepository.findBySiteId(siteId);
    }

    /**
     * 修改小车工装模型
     *
     * @param siteId
     * @param toolingModelBinding
     */
    public void updateToolingModel(Integer siteId, VehicleToolingModelBindingDTO toolingModelBinding) {
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        for (String id : toolingModelBinding.getIds()) {
            VehicleInfo vehicleInfo = commonSiteMemory.getVehicleInfoMap().get(id);
            if (vehicleInfo == null) {
                continue;
            }
            vehicleInfo.setToolingModelId(toolingModelBinding.getToolingModelId());
            vehicleInfoRepository.save(vehicleInfo);
        }
    }

    public List<VehicleInfo> getSiteVehicleInfoMemory(Integer siteId) {
        if (siteId != null) {
            CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
            return new ArrayList<>(commonSiteMemory.getVehicleInfoMap().values());
        }
        return null;
    }

    public List<VehicleInfo> getVehicleSortBattery(Integer siteId, boolean sortBattery, boolean sortBatteryVoltage) {
        CommonSiteMemory  commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        List<VehicleInfo> vehicleInfos     = new ArrayList<>();
        try {
            vehicleInfos = commonSiteMemory.getVehicleInfoMap().values().stream().sorted((v1, v2) -> {
                if (sortBattery) {
                    Float b1 = v1.getBattery();
                    Float b2 = v2.getBattery();
                    if (b1 == null) {
                        return -1;
                    } else if (b2 == null) {
                        return 1;
                    } else {
                        if (b1 > b2) {
                            return 1;
                        } else if (b2 > b1) {
                            return -1;
                        } else {
                            if (sortBatteryVoltage) {
                                Float bv1 = v1.getBatteryVoltage();
                                Float bv2 = v2.getBatteryVoltage();
                                if (bv1 == null) {
                                    return -1;
                                } else if (bv2 == null) {
                                    return 1;
                                } else {
                                    if (bv1 > bv2) {
                                        return 1;
                                    } else if (bv2 > bv1) {
                                        return -1;
                                    } else {
                                        return 0;
                                    }
                                }
                            } else {
                                return 0;
                            }
                        }
                    }
                }
                return 0;
            }).collect(Collectors.toList());
        } catch (IllegalArgumentException e) {
            rmsLogService.error(siteId, "小车电量排序异常:{}", Util.GSON.toJson(commonSiteMemory.getVehicleInfoMap()));
        }
        return vehicleInfos;
    }

    /**
     * 查询小车适配器信息
     *
     * @param siteId
     * @return
     */
    public Map<String, String> findAllVehicleAdapter(Integer siteId) {
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        Map<String, String> siteAdapterTypeMap = commonSiteMemory.vehicleModelMap.values().stream()
                .filter(item -> StringUtils.hasText(item.getAdapterType()) && StringUtils.hasText(item.getAdapterTypeTranslation()))
                .collect(Collectors.toMap(VehicleModel::getAdapterType, VehicleModel::getAdapterTypeTranslation, (existing, replacement) -> existing));
        Map<String, String> globalAdapterTypeSet = GlobalMemory.vehicleModelMap.values().stream()
                .filter(item -> StringUtils.hasText(item.getAdapterType()) && StringUtils.hasText(item.getAdapterTypeTranslation()))
                .collect(Collectors.toMap(VehicleModel::getAdapterType, VehicleModel::getAdapterTypeTranslation, (existing, replacement) -> existing));

        Map<String, String> result = new HashMap<>();
        result.putAll(siteAdapterTypeMap);
        result.putAll(globalAdapterTypeSet);

        result.replaceAll((k, v) -> i18nService.getValueFromI18n(v));

        return result;
    }
}