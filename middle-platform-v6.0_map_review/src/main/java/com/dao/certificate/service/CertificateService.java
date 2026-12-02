package com.dao.certificate.service;


import com.dao.certificate.ApplyCertificateURLRepository;
import com.dao.certificate.CertificateInfo;
import com.dao.certificate.CertificateRepository;
import com.dao.certificate.entity.ApplyCertificateURL;
import com.dao.certificate.entity.Certificate;
import com.dao.entity.vehicle.Vehicle;
import com.dao.certificate.dto.*;
import com.dao.common.log.RMSLogService;
import com.dao.memory.CommonSiteMemory;
import com.dao.memory.CommonSiteMemoryManager;
import com.dao.translate.MessageConstant;
import com.dao.common.version.AppVersionDTO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.index.Index;
import org.springframework.data.mongodb.core.index.IndexInfo;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;
import oshi.SystemInfo;
import oshi.hardware.*;
import oshi.software.os.NetworkParams;
import oshi.software.os.OperatingSystem;
import oshi.util.FormatUtil;
import java.text.DecimalFormat;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.stream.Collectors;

/**
 * @author altian
 * @description:
 * @date 2021-08-09 07:21
 */
@Slf4j
@Service
public class CertificateService {

    @Value("${highAvailable}")
    private Boolean highAvailable;

    @Value("${currentUrl}")
    private String currentUrl;

    @Value("${certificateUrl}")
    private String certificateUrl;

    private RMSLogService rmsLogService;

    @Autowired
    void initLog(RMSLogService rmsLogService) {
        rmsLogService.setLog(log);
        this.rmsLogService = rmsLogService;
    }

    @Autowired
    private MongoTemplate mongoTemplate;

    @Autowired
    private CertificateRepository certificateRepository;

    @Autowired
    private CommonSiteMemoryManager commonSiteMemoryManager;

    @Autowired
    private ApplyCertificateURLRepository applyCertificateURLRepository;

    private static String COLLECTION_NAME = "systemInfo";

//    public SystemInfoDTO getSystemInfoDTO() throws Exception {
//        SystemInfoDTO systemInfoDTO = commonSiteMemoryManager.getSystemInfoDTO();
//        if (systemInfoDTO == null) {
//            List<Certificate> certificates = certificateRepository.findAll();
//            if (!CollectionUtils.isEmpty(certificates)) {
//                Certificate certificate = certificates.get(0);
//                if (null != certificate && !CollectionUtils.isEmpty(certificate.getCertificate())) {
//                    String applyInfo = RSAEncrypt.decrypt(certificate.getCertificate().get(0), RSAEncrypt.privateKey);
//
//                    SystemInfoDTO info = Util.GSON.fromJson(applyInfo, SystemInfoDTO.class);
////                    if (null != info.getApplyToken()) {
////                        List<String> applyTokens = Util.GSON.fromJson(info.getApplyToken(), new TypeToken<List<String>>() {
////                        }.getType());
//////                        String indexName = info.getApplyToken();
//////                        if (info.getApplyToken().length() > 30) {
//////                            indexName = info.getApplyToken().substring(6, 26);
//////                        }
////                        StringBuffer stringBuffer = new StringBuffer();
////                        if(!CollectionUtils.isEmpty(applyTokens)){
////                            Integer subNum = 20/applyTokens.size();
////                            for(String token : applyTokens){
////                                String subToken = token.substring(0, subNum);
////                                stringBuffer.append(subToken);
////                            }
////                        }
////                        String indexName = stringBuffer.toString();
////                        if (validateSystemInfoIndex(indexName)) {
////                            info.setAuthorizedNo(certificate.getAuthorizedNo());
////
////                        }
////                    }
//                    systemInfoDTO = info;
//                    commonSiteMemoryManager.saveSystemInfoDTO(systemInfoDTO);
//                }
//            }
//        }
//        return systemInfoDTO;
//    }

    /**
     * 创建SystemInfo索引
     *
     * @param indexName
     */
    public boolean createSystemInfoIndex(String indexName) {
        if (!mongoTemplate.collectionExists(COLLECTION_NAME)) {
            mongoTemplate.createCollection(COLLECTION_NAME);
        }
        mongoTemplate.indexOps(COLLECTION_NAME).dropAllIndexes();
        Index index = new Index();
        index.on("id", Sort.Direction.ASC);
        index.named(indexName);
        mongoTemplate.indexOps(COLLECTION_NAME).ensureIndex(index);
        //commonSiteMemoryManager.removeSystemInfoDTO();
        return true;
    }

    /**
     * 获取SystemInfo索引name
     */
    public Boolean validateSystemInfoIndex(String indexName) {
        if (!mongoTemplate.collectionExists(COLLECTION_NAME)) {
            return false;
        }

        List<IndexInfo> indexInfos = mongoTemplate.indexOps(COLLECTION_NAME).getIndexInfo();
        List<IndexInfo> indexs = indexInfos.stream().filter(indexInfo -> !CollectionUtils.isEmpty(indexInfo.getIndexFields()) && indexInfo.getIndexFields().get(0).getKey().equals("id") && indexInfo.getName().equals(indexName)).collect(Collectors.toList());
        return !CollectionUtils.isEmpty(indexs);
    }

    /**
     * 删除当前systemInfo的索引和集合
     */
    public boolean dropSystemInfo(String indexName) {
        if (mongoTemplate.collectionExists(COLLECTION_NAME)) {
            mongoTemplate.indexOps(COLLECTION_NAME).dropIndex(indexName);
        }
        return true;
    }


    /**
     * 授权获取证书Certificate
     */
    public boolean getCertificateStatus() throws Exception {

        List<Certificate> certificates = certificateRepository.findAll();
        if (CollectionUtils.isEmpty(certificates)) {
            return false;
        } else {
            LimitValidationDTO limitValidationDTO = checkExpiryTime();
            return limitValidationDTO.isValid();
        }
    }

    /**
     * 校验vehicle数量是否超过授权证书限制
     *
     * @param vehicleStatusDTO
     * @return
     */
//    public LimitValidationDTO checkLoginVehicle(VehicleStatusDTO vehicleStatusDTO) throws Exception {
//        LimitValidationDTO limitValidationDTO = checkExpiryTime();
//        if (null != limitValidationDTO && !limitValidationDTO.isValid()) {
//            return limitValidationDTO;
//        }
//        //SystemInfoDTO systemInfoDTO = getSystemInfoDTO();
//        SystemInfoDTO systemInfoDTO = commonSiteMemoryManager.getSystemInfoDTO();
//        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(vehicleStatusDTO.getSiteId());
//        VehicleInfo vehicleInfo = commonSiteMemory.getVehicleInfoByvehicleCode(vehicleStatusDTO.getVehicleCode(),vehicleStatusDTO.getVehicleModel());
//        if (null != systemInfoDTO && null != vehicleStatusDTO && null == vehicleInfo) {
//            if (null != systemInfoDTO.getSupportVehicleScenes()) {
//                if (!systemInfoDTO.getSupportVehicleScenes().contains(vehicleStatusDTO.getVehicleType())) {
//                    return new LimitValidationDTO(false, getMessage("coordinator.certificate.supportvehicleTypes", vehicleStatusDTO.getVehicleType(), Util.GSON.toJson(systemInfoDTO.getSupportVehicleScenes())));
//                }
//            }
//            if (null != systemInfoDTO.getRealVehicleLimit()) {
//                if (!vehicleStatusDTO.getIsSimulator()) {
//                    int realQuantity = getVehicleQuantity(false);
//                    if (realQuantity >= systemInfoDTO.getRealVehicleLimit().intValue()) {
//                        return new LimitValidationDTO(false, getMessage("coordinator.certificate.realVehicleLimit", systemInfoDTO.getRealVehicleLimit()));
//                    }
//                }
//            }
//            if (null != systemInfoDTO.getVirtualVehicleLimit()) {
//                if (vehicleStatusDTO.getIsSimulator()) {
//                    int virtualQuantity = getVehicleQuantity(true);
//                    if (virtualQuantity >= systemInfoDTO.getVirtualVehicleLimit().intValue()) {
//                        return new LimitValidationDTO(false, getMessage("coordinator.certificate.virtualVehicleLimit", systemInfoDTO.getVirtualVehicleLimit()));
//                    }
//                }
//            }
//            if (null != systemInfoDTO.getTotalVehicleLimit()) {
//                int totalQuantity = getVehicleQuantity(null);
//                if (totalQuantity >= systemInfoDTO.getTotalVehicleLimit().intValue()) {
//                    return new LimitValidationDTO(false, getMessage("coordinator.certificate.totalVehicleLimit", systemInfoDTO.getTotalVehicleLimit()));
//                }
//            }
//        }
//        return new LimitValidationDTO(true, null);
//    }

    /**
     * 校验site数量是否超过授权证书限制
     *
     * @param siteQuantity
     * @return
     */
    /*public LimitValidationDTO checkSites(int siteQuantity) throws Exception {
        LimitValidationDTO limitValidationDTO = checkExpiryTime();
        if (null != limitValidationDTO && !limitValidationDTO.isValid()) {
            return limitValidationDTO;
        }
        SystemInfoDTO systemInfoDTO = getSystemInfoDTO();
        if (null != systemInfoDTO && null != systemInfoDTO.getSiteLimit()) {

            if (siteQuantity >= systemInfoDTO.getSiteLimit().intValue()) {
                return new LimitValidationDTO(false, getMessage("coordinator.certificate.siteLimit", systemInfoDTO.getSiteLimit()));
            }
        }
        return new LimitValidationDTO(true, null);
    }*/

    /**
     * 校验管理员类型是否超过授权证书限制
     *
     * @param level
     * @return
     */
    /*public LimitValidationDTO checkAdminType(int level) throws Exception {
        LimitValidationDTO limitValidationDTO = checkExpiryTime();
        if (null != limitValidationDTO && !limitValidationDTO.isValid()) {
            return limitValidationDTO;
        }
        SystemInfoDTO systemInfoDTO = getSystemInfoDTO();
        if (null != systemInfoDTO && null != systemInfoDTO.getAdminType()) {

            if (level > systemInfoDTO.getAdminType().intValue()) {
                return new LimitValidationDTO(false, getMessage("coordinator.certificate.adminType", systemInfoDTO.getAdminType()));
            }
        }
        return new LimitValidationDTO(true, null);
    }*/

    /**
     * 校验地图，逻辑区，线路，点位数量是否超过授权证书限制
     *
     * @param matrixMap
     * @param mapQuantity
     * @return
     */
//    public LimitValidationDTO checkMap(MatrixMap matrixMap, int mapQuantity) throws Exception {
////        LimitValidationDTO limitValidationDTO = checkExpiryTime();
////        if (null != limitValidationDTO && !limitValidationDTO.isValid()) {
////            return limitValidationDTO;
////        }
////        SystemInfoDTO systemInfoDTO = getSystemInfoDTO();
////        if (null != systemInfoDTO) {
////            if (null != systemInfoDTO.getMapLimit() && mapQuantity >= systemInfoDTO.getMapLimit().intValue()) {
////                return new LimitValidationDTO(false, getMessage("coordinator.certificate.map.mapLimit", systemInfoDTO.getMapLimit()));
////            }
////            if (null != matrixMap) {
////                List<LogicMap> logicMaps = matrixMap.getLogicAreaList();
////                if (null != logicMaps) {
////                    if (null != systemInfoDTO.getLogicPerMapLimit() && logicMaps.size() >= systemInfoDTO.getLogicPerMapLimit().intValue()) {
////                        return new LimitValidationDTO(false, getMessage("coordinator.certificate.map.logicPerMapLimit", systemInfoDTO.getLogicPerMapLimit()));
////                    }
////                    for (LogicMap logicMap : logicMaps) {
////                        if (null != logicMap) {
////                            Map<String, Scope> routeMap = logicMap.getRouteMap();
////                            if (null != routeMap) {
////                                int quantity = routeMap.size();
////                                if (null != systemInfoDTO.getScopePerLogicLimit() && quantity >= systemInfoDTO.getScopePerLogicLimit().intValue()) {
////                                    return new LimitValidationDTO(false, getMessage("coordinator.certificate.map.scopePerLogicLimit", systemInfoDTO.getScopePerLogicLimit()));
////                                }
////                            }
////                            long cellQuantity = matrixMap.getCellMap().values().stream().filter(cell -> cell.getLogicId().equals(logicMap.getId())).count();
////                            if (null != systemInfoDTO.getCellsPerLogicLimit() && cellQuantity >= systemInfoDTO.getCellsPerLogicLimit().intValue()) {
////                                return new LimitValidationDTO(false, getMessage("coordinator.certificate.map.cellsPerLogicLimit", systemInfoDTO.getCellsPerLogicLimit()));
////                            }
////                        }
////                    }
////                }
////            }
////        }
//        return new LimitValidationDTO(true, null);
//    }

    /**
     * 校验是否授权;校验证书时间是否超过过期日期
     *
     * @return
     */
    public LimitValidationDTO checkExpiryTime() throws Exception {
//        LimitValidationDTO versionLimitValidationDTO = checkVersion();
//        if (null != versionLimitValidationDTO && !versionLimitValidationDTO.isValid()) {
//            return versionLimitValidationDTO;
//        }
//        LimitValidationDTO limitValidationDTO = checkHighAvailable();
//        if (null != limitValidationDTO && !limitValidationDTO.isValid()) {
//            return limitValidationDTO;
//        }
//        SystemInfoDTO systemInfoDTO = getSystemInfoDTO();
//        if (null != systemInfoDTO && null != systemInfoDTO.getLastDay()) {
//            if (System.currentTimeMillis() > systemInfoDTO.getLastDay() * 1000) {
//                return new LimitValidationDTO(false, getMessage("coordinator.certificate.expired", longToDate(systemInfoDTO.getLastDay() * 1000)));
//            }
//        }
//        if (null == systemInfoDTO) {
//            return new LimitValidationDTO(false, getMessage("coordinator.certificate.noAuth"));
//        }
        return new LimitValidationDTO(true, null);
    }

    /**
     * 验证高可用版本，授权的高可用和实际是否高可用
     * @return
     * @throws Exception
     */
    public LimitValidationDTO checkHighAvailable() throws Exception {
        //SystemInfoDTO systemInfoDTO = getSystemInfoDTO();
        CertificateInfo systemInfoDTO = commonSiteMemoryManager.getSystemInfoDTO();
        if(highAvailable == null){
            highAvailable = false;
        }
        if(systemInfoDTO != null){
            if(systemInfoDTO.getIsHighAvailable()){
                if(!highAvailable){
                    return new LimitValidationDTO(false, getMessage(MessageConstant.PLATFORM_CERTIFICATE_HIGHAVAILABLE));
                }
            }else{
                if(highAvailable){
                    return new LimitValidationDTO(false, getMessage(MessageConstant.PLATFORM_CERTIFICATE_NOTHIGHAVAILABLE));
                }
            }
        }
        if (null == systemInfoDTO) {
            return new LimitValidationDTO(false, getMessage(MessageConstant.PLATFORM_CERTIFICATE_NOAUTH));
        }
        return new LimitValidationDTO(true, null);
    }


    /**
     * 校验授权版本和实际版本
     * @return
     */
    public LimitValidationDTO checkVersion() throws Exception {
        //SystemInfoDTO systemInfoDTO = getSystemInfoDTO();
        CertificateInfo systemInfoDTO = commonSiteMemoryManager.getSystemInfoDTO();
        if(systemInfoDTO != null){
            Map<String, AppVersionDTO> wcsVersion = commonSiteMemoryManager.getVersion();
            AppVersionDTO mixVehicleVersion = wcsVersion.get("MixVehicle");
            if(mixVehicleVersion != null){
                String releaseVersion = mixVehicleVersion.getVersion();
                String certificateVersion = systemInfoDTO.getVersion();
                if(releaseVersion.contains("git")){
                    return new LimitValidationDTO(true, null);
                }
                List<String> releaseVersionNum = Arrays.asList(releaseVersion.split("\\."));
                List<String> certificateVersionNum = Arrays.asList(certificateVersion.split("\\."));
                if(Integer.valueOf(releaseVersionNum.get(0)) > Integer.valueOf(certificateVersionNum.get(0))){
                    return new LimitValidationDTO(false, getMessage(MessageConstant.PLATFORM_CERTIFICATE_VERSION_MISMATCH));
                }

                if(Integer.valueOf(releaseVersionNum.get(0)) == Integer.valueOf(certificateVersionNum.get(0))
                        && Integer.valueOf(releaseVersionNum.get(1)) > Integer.valueOf(certificateVersionNum.get(1))){
                    return new LimitValidationDTO(false, getMessage(MessageConstant.PLATFORM_CERTIFICATE_VERSION_MISMATCH));
                }

            }
        }
        if (null == systemInfoDTO) {
            return new LimitValidationDTO(false, getMessage(MessageConstant.PLATFORM_CERTIFICATE_NOAUTH));
        }
        return new LimitValidationDTO(true, null);
    }

    public int getCertificateQuantity() {

        List<Certificate> certificates = certificateRepository.findAll();
        if (CollectionUtils.isEmpty(certificates)) {
            return 0;
        } else {
            return certificates.size();
        }
    }

    /**
     * 授权获取证书Certificate
     */
    public Certificate getCertificate() {

        List<Certificate> certificates = certificateRepository.findAll();
        if (CollectionUtils.isEmpty(certificates)) {
            return null;
        } else {
            return certificates.get(0);
        }
    }

    /**
     * 获取国际化之后的消息内容
     *
     * @param messageKey
     * @param arguments
     * @return
     */
    public String getMessage(String messageKey, Object... arguments) {
        /*String languageType = UserThreadLocalManager.getUserLanguage();
        String translateValue = i18nService.getValueFromI18nByLanguage(messageKey, languageType);
        if (StringUtils.isNotEmpty(translateValue)) {
            FormattingTuple ft = MessageFormatter.arrayFormat(translateValue, arguments);
            return ft.getMessage();
        } else {
            return messageKey;
        }*/
        return messageKey;
    }

    /**
     * @param time 毫秒数
     * @return String yyyy-MM-dd HH:mm:ss
     * @Description: Long类型毫秒数转换成日期
     */
    private String longToDate(long time) {
        Date convertDate = new Date(time);
        SimpleDateFormat sd = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        return sd.format(convertDate);
    }

    public int getVehicleQuantity(Boolean isVirtualVehicle){
        int quantity = 0;
        Set<Integer> siteIds = commonSiteMemoryManager.getSiteIds();
        for(Integer siteId : siteIds){
            CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
            Collection<Vehicle> vehicles = commonSiteMemory.getVehicleMap().values();
            if (null != vehicles) {
                for (Vehicle vehicle : vehicles) {
                    if (null == isVirtualVehicle) {
                        quantity = quantity + 1;
                    } else {
                        if (isVirtualVehicle) {
                            if (null != vehicle && vehicle.getIsSimulator()) {
                                quantity = quantity + 1;
                            }
                        } else {
                            if (null == vehicle.getIsSimulator() || !vehicle.getIsSimulator()) {
                                quantity = quantity + 1;
                            }
                        }
                    }
                }
            }
        }

        return quantity;
    }


    public SystemHardwareInfoDTO getSystemHardwareInfo() {
        SystemInfo si = new SystemInfo();
        HardwareAbstractionLayer hal = si.getHardware();
        OperatingSystem os = si.getOperatingSystem();

        SystemHardwareInfoDTO systemHardwareInfoDTO = new SystemHardwareInfoDTO();
        ComputerSystem computerSystem = hal.getComputerSystem();
        systemHardwareInfoDTO.setManufacturer(computerSystem.getManufacturer());
        systemHardwareInfoDTO.setModel(computerSystem.getModel());
        systemHardwareInfoDTO.setSerialnumber(computerSystem.getSerialNumber());
        //firmware
        SystemFirmwareDTO systemFirmwareDTO = new SystemFirmwareDTO();
        Firmware firmware = computerSystem.getFirmware();
        systemFirmwareDTO.setManufacturer(firmware.getManufacturer());
        systemFirmwareDTO.setName(firmware.getName());
        systemFirmwareDTO.setDescription(firmware.getDescription());
        systemFirmwareDTO.setVersion(firmware.getVersion());
        systemFirmwareDTO.setReleaseDate(firmware.getReleaseDate() == null ? "unknown"
                : firmware.getReleaseDate() == null ? "unknown" : FormatUtil.formatDate(firmware.getReleaseDate()));
        systemHardwareInfoDTO.setFirmware(systemFirmwareDTO);
        //baseboard
        SystemBaseboardDTO systemBaseboardDTO = new SystemBaseboardDTO();
        Baseboard baseboard = computerSystem.getBaseboard();
        systemBaseboardDTO.setManufacturer(baseboard.getManufacturer());
        systemBaseboardDTO.setModel(baseboard.getModel());
        systemBaseboardDTO.setSerialnumber(baseboard.getSerialNumber());
        systemBaseboardDTO.setVersion(baseboard.getVersion());
        systemHardwareInfoDTO.setBaseboard(systemBaseboardDTO);
        //processor
        CentralProcessor processor = hal.getProcessor();
        systemHardwareInfoDTO.setProcessor(processor.toString());
        systemHardwareInfoDTO.setPhysicalProcessorCount(processor.getPhysicalProcessorCount());
        systemHardwareInfoDTO.setLogicalProcessorCount(processor.getLogicalProcessorCount());
        systemHardwareInfoDTO.setIdentifier(processor.getIdentifier());
        systemHardwareInfoDTO.setProcessorID(processor.getProcessorID());
        systemHardwareInfoDTO.setProcessorUpdate(FormatUtil.formatElapsedSecs(processor.getSystemUptime()));
        //memory
        GlobalMemory memory = hal.getMemory();
        systemHardwareInfoDTO.setTotalMemory(FormatUtil.formatBytes(memory.getTotal()));
        systemHardwareInfoDTO.setAvailableMemory(FormatUtil.formatBytes(memory.getAvailable()));
        systemHardwareInfoDTO.setUsedMemory(FormatUtil.formatBytes(memory.getTotal() - memory.getAvailable()));
        //cpu
        long[] prevTicks = processor.getSystemCpuLoadTicks();
        oshi.util.Util.sleep(1000);
        long[] ticks = processor.getSystemCpuLoadTicks();
        long user = ticks[CentralProcessor.TickType.USER.getIndex()] - prevTicks[CentralProcessor.TickType.USER.getIndex()];
        long nice = ticks[CentralProcessor.TickType.NICE.getIndex()] - prevTicks[CentralProcessor.TickType.NICE.getIndex()];
        long sys = ticks[CentralProcessor.TickType.SYSTEM.getIndex()] - prevTicks[CentralProcessor.TickType.SYSTEM.getIndex()];
        long idle = ticks[CentralProcessor.TickType.IDLE.getIndex()] - prevTicks[CentralProcessor.TickType.IDLE.getIndex()];
        long iowait = ticks[CentralProcessor.TickType.IOWAIT.getIndex()] - prevTicks[CentralProcessor.TickType.IOWAIT.getIndex()];
        long irq = ticks[CentralProcessor.TickType.IRQ.getIndex()] - prevTicks[CentralProcessor.TickType.IRQ.getIndex()];
        long softirq = ticks[CentralProcessor.TickType.SOFTIRQ.getIndex()] - prevTicks[CentralProcessor.TickType.SOFTIRQ.getIndex()];
        long steal = ticks[CentralProcessor.TickType.STEAL.getIndex()] - prevTicks[CentralProcessor.TickType.STEAL.getIndex()];
        long totalCpu = user + nice + sys + idle + iowait + irq + softirq + steal;
        systemHardwareInfoDTO.setSystemProcessorRate(new DecimalFormat("#.##%").format(sys * 1.0 / totalCpu));
        systemHardwareInfoDTO.setUserProcessorRate(new DecimalFormat("#.##%").format(user * 1.0 / totalCpu));
        systemHardwareInfoDTO.setFreeProcessorRate(new DecimalFormat("#.##%").format(idle * 1.0 / totalCpu));

        systemHardwareInfoDTO.setProcesses(os.getProcessCount());
        systemHardwareInfoDTO.setThreads(os.getThreadCount());

        NetworkIF[] networkIFs = hal.getNetworkIFs();
        List<NetworkIF> networkIFS = Arrays.asList(networkIFs);
        List<SystemNetworkDTO> systemNetworkDTOS = new ArrayList<>();
        for (NetworkIF networkIF : networkIFS){
            SystemNetworkDTO systemNetworkDTO = new SystemNetworkDTO();
            systemNetworkDTO.setName(networkIF.getName()+"("+networkIF.getDisplayName()+")");
            systemNetworkDTO.setAddress(networkIF.getMacaddr());
            systemNetworkDTO.setMtu(String.valueOf(networkIF.getMTU()));
            systemNetworkDTO.setSpeed(FormatUtil.formatValue(networkIF.getSpeed(), "bps"));
            systemNetworkDTO.setIPv4(Arrays.toString(networkIF.getIPv4addr()));
            systemNetworkDTO.setIPv4(Arrays.toString(networkIF.getIPv6addr()));
            systemNetworkDTOS.add(systemNetworkDTO);
        }
        systemHardwareInfoDTO.setSystemNetworkDTOS(systemNetworkDTOS);

        NetworkParams networkParams = os.getNetworkParams();
        systemHardwareInfoDTO.setHostName(networkParams.getHostName());
        systemHardwareInfoDTO.setDomainName(networkParams.getDomainName());
        systemHardwareInfoDTO.setDnsService(Arrays.toString(networkParams.getDnsServers()));
        systemHardwareInfoDTO.setIpv4Gateway(networkParams.getIpv4DefaultGateway());
        systemHardwareInfoDTO.setIpv4Gateway(networkParams.getIpv6DefaultGateway());
        return systemHardwareInfoDTO;
    }

    /**
     * 保存请求证书验证码的地址
     * @param url
     */
    public ApplyCertificateURL saveApplyUrl(String url){
        //先删掉原有的地址
        applyCertificateURLRepository.deleteAll();
        ApplyCertificateURL applyCertificateURL = new ApplyCertificateURL();
        applyCertificateURL.setApplyUrl(url);
        return applyCertificateURLRepository.save(applyCertificateURL);
    }

    /**
     * 获取验证证书地址
     * @return
     */
    public String getApplyUrl(){
        List<ApplyCertificateURL> certificateURLList = applyCertificateURLRepository.findAll();
        String url = null;
        if (!CollectionUtils.isEmpty(certificateURLList)){
            ApplyCertificateURL applyCertificateURL = certificateURLList.get(0);
            url = applyCertificateURL.getApplyUrl();
        }

        if (url == null){
            url = certificateUrl;
        }
        return url;
    }
}

