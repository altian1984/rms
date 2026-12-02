package com.dao.certificate.service;


import com.dao.certificate.*;
import com.dao.certificate.dto.LimitValidationDTO;
import com.dao.certificate.dto.SystemHardwareDTO;
import com.dao.certificate.entity.*;
import com.dao.common.log.RMSLogService;
import com.dao.common.version.AppVersionDTO;
import com.dao.entity.device.DeviceEntity;
import com.dao.entity.vehicle.Vehicle;
import com.dao.interceptor.UserThreadLocalManager;
import com.dao.common.annotation.LazyInjectOnce;
import com.dao.matrixMap.entity.*;
import com.dao.memory.CommonSiteMemory;
import com.dao.memory.CommonSiteMemoryManager;
import com.dao.memory.GlobalMemory;
import com.dao.sso.repository.UserRepository;
import com.dao.translate.I18nService;
import com.dao.translate.MessageConstant;
import com.dao.util.*;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.helpers.FormattingTuple;
import org.slf4j.helpers.MessageFormatter;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.index.IndexInfo;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;
import org.springframework.web.client.RestTemplate;
import oshi.SystemInfo;
import oshi.hardware.CentralProcessor;
import oshi.hardware.ComputerSystem;
import oshi.hardware.HardwareAbstractionLayer;
import oshi.software.os.OperatingSystem;

import java.net.InetAddress;
import java.net.NetworkInterface;
import java.net.SocketException;
import java.net.UnknownHostException;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * @author altian
 * @description:
 * @date 2021-08-09 07:21
 */
@Slf4j
@Service
public class SystemInfoService {


    //private Logger logger = LoggerFactory.getLogger(SystemInfoService.class);

    @Value("${highAvailable}")
    private Boolean highAvailable;

    @Value("${currentUrl}")
    private String currentUrl;

    private static byte[] macAddress;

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

    @LazyInjectOnce
    private I18nService i18nService;

    @Autowired
    private CommonSiteMemoryManager commonSiteMemoryManager;

    @Autowired
    private VerificationRepository verificationRepository;

    @Autowired
    private CertificateService certificateService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private VerificationCodeHistoryRepository verificationCodeHistoryRepository;

    private Map<String, AppVersionDTO> versionMap = new NullSafeConcurrentMap<>();

    private static String COLLECTION_NAME = "DaoSystemInfo";

    /**
     * 存储用户能够访问外网
     */
    public Map<String, Boolean> canNetworking = new HashMap<>();

    @Autowired
    private RestTemplate restTemplate;


    /**
     * coord的版本推送到sso
     * @param appVersionDTOMap
     * @return
     */
    public Map<String, AppVersionDTO> saveAppVersion(Map<String, AppVersionDTO> appVersionDTOMap) {
        versionMap.putAll(appVersionDTOMap);
        return versionMap;
    }

//    public SystemInfoDTO getSystemInfoDTO() throws Exception {
//        if (systemInfoDTO == null){
//            List<Certificate> certificates = certificateRepository.findAll();
//            if (!CollectionUtils.isEmpty(certificates)) {
//                Certificate certificate = certificates.get(0);
//                if (null != certificate && !CollectionUtils.isEmpty(certificate.getCertificate())) {
//                    String applyInfo = RSAEncrypt.decrypt(certificate.getCertificate().get(0), RSAEncrypt.privateKey);
//                    SystemInfoDTO info = Util.GSON.fromJson(applyInfo, SystemInfoDTO.class);
////                    if (null != info.getApplyToken()) {
////                        List<String> applyTokens = Util.GSON.fromJson(info.getApplyToken(), new TypeToken<List<String>>() {
////                        }.getType());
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
////                            systemInfoDTO = info;
////                        }
////                    }
//                    systemInfoDTO = info;
//                }
//            }
//        }
//        return systemInfoDTO;
//    }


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
        CertificateInfo systemInfoDTO = commonSiteMemoryManager.getSystemInfoDTO();
        List<Certificate> certificates = certificateRepository.findAll();
        if (CollectionUtils.isEmpty(certificates)) {
            return false;
        } else {
            LimitValidationDTO limitValidationDTO = checkExpiryTime(systemInfoDTO);
            return limitValidationDTO.isValid();
        }
    }

//    /**
//     * 验证pda用户数量
//     * @return
//     * @throws Exception
//     */
//    public LimitValidationDTO checkPdaUser() throws Exception {
//        SystemInfoDTO systemInfoDTO = commonSiteMemoryManager.getSystemInfoDTO();
//        LimitValidationDTO limitValidationDTO = checkExpiryTime(systemInfoDTO);
//        if (null != limitValidationDTO && !limitValidationDTO.isValid()) {
//            return limitValidationDTO;
//        }
//        List<User> userList = userRepository.findAll();
//        List<User> pdaUsers = userList.stream().filter(user -> LoginTerminalType.PDA.equals(user.getLoginTerminalType()) || LoginTerminalType.ALL.equals(user.getLoginTerminalType())).collect(Collectors.toList());
//        if (null != systemInfoDTO && systemInfoDTO.getPDALimit() != null){
//            if (pdaUsers.size() >=  systemInfoDTO.getPDALimit()){
//                return new LimitValidationDTO(false, getMessage("platform.certificate.pdaLimit", systemInfoDTO.getPDALimit()));
//            }
//        }
//        return new LimitValidationDTO(true, null);
//    }

//    public LimitValidationDTO checkElevatorLimit(Integer siteId) throws Exception{
//        SystemInfoDTO systemInfoDTO = commonSiteMemoryManager.getSystemInfoDTO();
//        LimitValidationDTO limitValidationDTO = checkExpiryTime(systemInfoDTO);
//        if (null != limitValidationDTO && !limitValidationDTO.isValid()) {
//            return limitValidationDTO;
//        }
//        List<DeviceEntity> allDeviceFromMemory = deviceService.findSiteAllDeviceFromMemory(siteId);
//        List<DeviceEntity> registeredDevice = allDeviceFromMemory.stream().filter(deviceEntity -> deviceEntity.isHasRegistered() == true).collect(Collectors.toList());
//        Map<String,DeviceType> deviceTypeMap= context.getBeansOfType(DeviceType.class);
//        if(deviceTypeMap == null) return new ArrayList<>();
//        List<DeviceType> deviceTypes = new ArrayList(deviceTypeMap.values());
//        for (DeviceEntity deviceEntity : registeredDevice){
//
//        }
//
//    }

    /**
     * 校验vehicle数量是否超过授权证书限制
     *
     * @param vehicle
     * @return
     */
    public LimitValidationDTO checkLoginVehicle(Integer siteId,Vehicle vehicle) throws Exception {
        CertificateInfo systemInfoDTO = commonSiteMemoryManager.getSystemInfoDTO();
        LimitValidationDTO limitValidationDTO = checkExpiryTime(systemInfoDTO);
        if (null != limitValidationDTO && !limitValidationDTO.isValid()) {
            return limitValidationDTO;
        }
        //SystemInfoDTO systemInfoDTO = getSystemInfoDTO();
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        if (null != systemInfoDTO && null != vehicle) {
//            if (null != systemInfoDTO.getSupportVehicleScenes()) {
//                if (!systemInfoDTO.getSupportVehicleScenes().contains(vehicleStatusDTO.getVehicleType())) {
//                    return new LimitValidationDTO(false, getMessage("coordinator.certificate.supportvehicleTypes", vehicleStatusDTO.getVehicleType(), Util.GSON.toJson(systemInfoDTO.getSupportVehicleScenes())));
//                }
//            }
            Map<String,VehicleLimitInfo> vehicleLimitInfoMap = systemInfoDTO.getVehicleLimitInfoMap();
            if(vehicleLimitInfoMap != null && vehicleLimitInfoMap.containsKey(vehicle.getVehicleType())){
                VehicleLimitInfo vehicleLimitInfo = vehicleLimitInfoMap.get(vehicle.getVehicleType());
                if(vehicleLimitInfo.getVehicleLimit() != null){
                    int quantity = 0;
                    Set<Integer> siteIds = commonSiteMemoryManager.getSiteIds();
                    for(Integer site : siteIds){
                        CommonSiteMemory siteMemory = commonSiteMemoryManager.getSiteMemory(site);
                        Collection<Vehicle> vehicles = siteMemory.getVehicleMap().values();
                        if (null != vehicles) {
                            for (Vehicle v : vehicles) {
                                if(vehicle.getVehicleType().equals(v.getVehicleType())){
                                    quantity += 1;
                                }
                            }
                        }
                    }
                    if(quantity >= vehicleLimitInfo.getVehicleLimit()){
                        return new LimitValidationDTO(false, getMessage(MessageConstant.PLATFORM_CERTIFICATE_TYPEVEHICLELIMIT, vehicleLimitInfo.getVehicleType(), vehicleLimitInfo.getVehicleLimit()));
                    }
                }
            }
        }
        return new LimitValidationDTO(true, null);
    }




    /**
     * 校验site数量是否超过授权证书限制
     *
     * @param siteQuantity
     * @return
     */
    public LimitValidationDTO checkSites(int siteQuantity, CertificateInfo systemInfoDTO) throws Exception {
        LimitValidationDTO limitValidationDTO = checkExpiryTime(systemInfoDTO);
        if (null != limitValidationDTO && !limitValidationDTO.isValid()) {
            rmsLogService.debug(null,"校验日期完成:"+Util.GSON.toJson(limitValidationDTO));
            return limitValidationDTO;
        }
        //SystemInfoDTO systemInfoDTO = getSystemInfoDTO();
        if (null != systemInfoDTO && null != systemInfoDTO.getSiteLimit()) {
            if (siteQuantity >= systemInfoDTO.getSiteLimit().intValue()) {
                return new LimitValidationDTO(false, getMessage(MessageConstant.PLATFORM_CERTIFICATE_siteLIMIT, systemInfoDTO.getSiteLimit()));
            }
        }
        return new LimitValidationDTO(true, null);
    }

    /**
     * 校验管理员类型是否超过授权证书限制
     *
     * @param level
     * @return
     */
    public LimitValidationDTO checkAdminType(int level, CertificateInfo systemInfoDTO) throws Exception {
        LimitValidationDTO limitValidationDTO = checkExpiryTime(systemInfoDTO);
        if (null != limitValidationDTO && !limitValidationDTO.isValid()) {
            return limitValidationDTO;
        }
        //SystemInfoDTO systemInfoDTO = getSystemInfoDTO();
        if (null != systemInfoDTO && null != systemInfoDTO.getAdminType()) {
            rmsLogService.debug(null,"校验checkAdminType管理员超过授权证书限制,限制:"+systemInfoDTO.getAdminType().intValue()+",当前level:"+level);
            if (level > systemInfoDTO.getAdminType().intValue()) {
                return new LimitValidationDTO(false, getMessage(MessageConstant.PLATFORM_CERTIFICATE_ADMINTYPE, systemInfoDTO.getAdminType()));
            }
        }
        return new LimitValidationDTO(true, null);
    }

    /**
     * 校验是否授权;校验证书时间是否超过过期日期
     *
     * @return
     */
    public LimitValidationDTO checkExpiryTime(CertificateInfo systemInfoDTO) throws Exception {
        LimitValidationDTO versionLimitValidationDTO = checkVersion(systemInfoDTO);
        if (null != versionLimitValidationDTO && !versionLimitValidationDTO.isValid()) {
            rmsLogService.debug(null,"版本校验完，:"+Util.GSON.toJson(versionLimitValidationDTO));
            return versionLimitValidationDTO;
        }
        LimitValidationDTO checkAcceptanceDay = checkAcceptanceDay(systemInfoDTO);
        if (null != checkAcceptanceDay && !checkAcceptanceDay.isValid()) {
            return checkAcceptanceDay;
        }
        //验证高可用
//        LimitValidationDTO limitValidationDTO = checkHighAvailable(systemInfoDTO);
//        if (null != limitValidationDTO && !limitValidationDTO.isValid()) {
//            rmsLogService.debug(null,"高可用校验完，:"+Util.GSON.toJson(limitValidationDTO));
//            return limitValidationDTO;
//        }

        //SystemInfoDTO systemInfoDTO = getSystemInfoDTO();
//        rmsLogService.debug(null,"开始校验日期，:"+Util.GSON.toJson(systemInfoDTO));
        if (null != systemInfoDTO && null != systemInfoDTO.getLastDay()) {
//            rmsLogService.debug(null,"开始校验日期，当前日期:"+Util.GSON.toJson(System.currentTimeMillis()) + "，证书日期:" + Util.GSON.toJson(systemInfoDTO.getLastDay()));
            if (System.currentTimeMillis() > systemInfoDTO.getLastDay()) {
                //rmsLogService.debug(null,"开始校验日期，:"+Util.GSON.toJson(systemInfoDTO));
                //rmsLogService.debug(null,"开始校验日期，当前日期:"+Util.GSON.toJson(System.currentTimeMillis()) + "，证书日期:" + Util.GSON.toJson(systemInfoDTO.getLastDay()));
                return new LimitValidationDTO(false, getMessage(MessageConstant.PLATFORM_CERTIFICATE_EXPIRED, longToDate(systemInfoDTO.getLastDay())));
            }
        }
        if (null == systemInfoDTO) {
            rmsLogService.debug(null,"开始校验日期，:"+Util.GSON.toJson(systemInfoDTO));
            return new LimitValidationDTO(false, getMessage(MessageConstant.PLATFORM_CERTIFICATE_NOAUTH));
        }
        return new LimitValidationDTO(true, null);
    }

    /**
     * 验证高可用版本，授权的高可用和实际是否高可用
     * @return
     * @throws Exception
     */
    public LimitValidationDTO checkHighAvailable(CertificateInfo systemInfoDTO) throws Exception {
        //SystemInfoDTO systemInfoDTO = getSystemInfoDTO();
        rmsLogService.debug(null,"开始校验高可用，systemInfoDTO:"+Util.GSON.toJson(systemInfoDTO));
        if(systemInfoDTO != null){
            rmsLogService.debug(null,"是否授权高可用:"+Util.GSON.toJson(systemInfoDTO.getIsHighAvailable()) + "，环境是否高可用:" + highAvailable);
            if (highAvailable == null){
                rmsLogService.debug(null,"环境是否高可用为null");
                highAvailable = false;
            }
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
    public LimitValidationDTO checkVersion(CertificateInfo systemInfoDTO) throws Exception {
        //SystemInfoDTO systemInfoDTO = getSystemInfoDTO();
//        rmsLogService.debug(null,"开始校验版本，systemInfoDTO:"+Util.GSON.toJson(systemInfoDTO));
        if(systemInfoDTO != null){
            //Map<String, AppVersionDTO> wcsVersion = this.versionMap;
            Map<String, AppVersionDTO> version = commonSiteMemoryManager.getVersion();
            AppVersionDTO mixVehicleVersion = version.get("Dao");
//            rmsLogService.debug(null,"Dao版本，DaoVersion:"+Util.GSON.toJson(mixVehicleVersion)+",证书版本:" + systemInfoDTO.getVersion());
            if(mixVehicleVersion != null){
                String releaseVersion = mixVehicleVersion.getVersion();
                String certificateVersion = systemInfoDTO.getVersion();
                if(releaseVersion.contains("git")){
                    return new LimitValidationDTO(true, null);
                }
                List<String> releaseVersionNum = Arrays.asList(releaseVersion.split("\\."));
                List<String> certificateVersionNum = Arrays.asList(certificateVersion.split("\\."));
                Pattern p = Pattern.compile("\\d+");

                String releaseVersionNum0 = releaseVersionNum.get(0);
                Matcher m0 = p.matcher(releaseVersionNum0);
                Integer releaseNum0 = null;
                if(m0.find()) {
                    releaseNum0 = Integer.parseInt(m0.group());
                }
                if(releaseNum0 == null){
                    return new LimitValidationDTO(false, getMessage(MessageConstant.PLATFORM_CERTIFICATE_VERSION_MISMATCH));
                }

                if(releaseNum0 > Integer.valueOf(certificateVersionNum.get(0))){
                    //rmsLogService.debug(null,"Dao版本，DaoVersion:"+Util.GSON.toJson(mixVehicleVersion)+",证书版本:" + systemInfoDTO.getVersion());
                    return new LimitValidationDTO(false, getMessage(MessageConstant.PLATFORM_CERTIFICATE_VERSION_MISMATCH));
                }

                if(releaseNum0 == Integer.valueOf(certificateVersionNum.get(0))
                        && Integer.valueOf(releaseVersionNum.get(1)) > Integer.valueOf(certificateVersionNum.get(1))){
                    //rmsLogService.debug(null,"Dao版本，DaoVersion:"+Util.GSON.toJson(mixVehicleVersion)+",证书版本:" + systemInfoDTO.getVersion());
                    return new LimitValidationDTO(false, getMessage(MessageConstant.PLATFORM_CERTIFICATE_VERSION_MISMATCH));
                }

            }else {
                //rmsLogService.debug(null,"Dao版本，DaoVersion:"+Util.GSON.toJson(mixVehicleVersion)+",证书版本:" + systemInfoDTO.getVersion());
                return new LimitValidationDTO(false, getMessage(MessageConstant.PLATFORM_CERTIFICATE_VERSIONMISS));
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
        String languageType = UserThreadLocalManager.getUserLanguage();
        String translateValue = i18nService.getValueFromI18nByLanguage(messageKey, languageType);
        if (StringUtils.isNotEmpty(translateValue)) {
            FormattingTuple ft = MessageFormatter.arrayFormat(translateValue, arguments);
            return ft.getMessage();
        } else {
            return messageKey;
        }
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

    /**
     * 获取本地mac地址
     * @return
     */
    public static String getLocalMacAddress() {
        try {
            InetAddress ip = InetAddress.getLocalHost();
            if (null != ip) {
                NetworkInterface network = NetworkInterface.getByInetAddress(ip);
                if (null != network) {
                    // 得到byte[]类型的mac数组
                    macAddress = network.getHardwareAddress();
                }
            }
        } catch (SocketException e) {
            e.printStackTrace();
        } catch (UnknownHostException e) {
            e.printStackTrace();
        }
        StringBuffer sb = new StringBuffer();
        if(macAddress != null){
            for (byte part : macAddress) {                                   //将byte[]类型的mac地址转化成字符串类型
                sb.append('-')
                        .append("0123456789ABCDEF".charAt((part >> 4) & 0X0F))   //取出每个字节的前四位将其转化成十六进制整形数
                        .append("0123456789ABCDEF".charAt(part & 0X0F));     //取出每个字节的后四位将其转化成十六进制整形数
            }
            return sb.substring(1).toString();
        }
        return sb.toString();
    }

    public void initSystemHardwareInfo(){
        SystemHardwareDTO systemHardwareDTO = new SystemHardwareDTO();
        SystemInfo si = new SystemInfo();
        HardwareAbstractionLayer hal = si.getHardware();
        OperatingSystem os = si.getOperatingSystem();

        ComputerSystem computerSystem = hal.getComputerSystem();
//        systemHardwareDTO.setManufacturer(computerSystem.getManufacturer());
//        systemHardwareDTO.setModel(computerSystem.getModel());
        systemHardwareDTO.setSerialnumber(computerSystem.getSerialNumber());

        System.out.println("manufacturer: " + computerSystem.getManufacturer());
        System.out.println("model: " + computerSystem.getModel());
        System.out.println("serialnumber: " + computerSystem.getSerialNumber());

        CentralProcessor processor = hal.getProcessor();
        System.out.println("Identifier: " + processor.getIdentifier());
        System.out.println("ProcessorID: " + processor.getProcessorID());
        systemHardwareDTO.setIdentifier(processor.getIdentifier());
        systemHardwareDTO.setProcessorId(processor.getProcessorID());
        String localMacAddress = this.getLocalMacAddress();
        systemHardwareDTO.setMacAddress(localMacAddress);
        rmsLogService.debug(null,"manufacturer: " + computerSystem.getManufacturer()+";model: " +
                computerSystem.getModel()+";serialnumber: " + computerSystem.getSerialNumber()
                +";Identifier: " + processor.getIdentifier()+";ProcessorID: " + processor.getProcessorID()+
                ";macAddress: " + localMacAddress);

        List<Verification> verifications = verificationRepository.findAll();
        Verification certificate;
        if (!CollectionUtils.isEmpty(verifications)){
            certificate = verifications.get(0);
            certificate.setStatus(false);
            //判断证书有没有过期
            CertificateInfo systemInfoDTO = certificate.getSystemInfoDTO();
            long current = System.currentTimeMillis();
            long zeroTime=current/(1000*3600*24)*(1000*3600*24)-TimeZone.getDefault().getRawOffset();
            if (systemInfoDTO != null){
                systemInfoDTO.setAcceptanceDay(certificate.getAcceptanceDay());
                certificate.getSystemInfoDTO().setAcceptanceDay(certificate.getAcceptanceDay());
                if (zeroTime <= (systemInfoDTO.getLastDay())){ //授权时间正常
                    String licenseId = systemInfoDTO.getLicenseId();
                    Integer startUpTimes = certificate.getStartUpTimes();
                    certificate.setStartUpTimes(startUpTimes + 1);
                    certificate.setSystemHardwareDTO(systemHardwareDTO);
                    int startUpCode = (int) (((Math.random() * 9) + 1) * 100000);
                    certificate.setStartUpCode(startUpCode);
                    String sysInfoJson = com.dao.util.Util.GSON.toJson(systemInfoDTO);
                    String sysInfoToken = null;
                    try {
                        sysInfoToken = Base64.getEncoder().encodeToString(sysInfoJson.getBytes(StandardCharsets.UTF_8));
                    } catch (Exception e) {
                        e.printStackTrace();
                    }
                    StringBuffer stringBuffer = new StringBuffer();
                    if(!StringUtils.isEmpty(sysInfoToken)){
                        String subToken = sysInfoToken.substring(0, 6);
                        stringBuffer.append(subToken);
                    }
                    String indexName = stringBuffer.toString();
                    certificateService.createSystemInfoIndex(indexName);
                    String applyInfo = Util.GSON.toJson(certificate);
                    rmsLogService.debug(null,"授权信息加载成功[{}]",applyInfo);
//                certificateService.createSystemInfoIndex(String.valueOf(startUpCode));
                    Integer startUpCodeTimes = verificationCodeHistoryRepository.countByLicenseId(certificate.getLicenseId());
                    certificate.setCheckTimes(startUpCodeTimes);
                    EncryptionInfo encryptionInfo = new EncryptionInfo();
                    encryptionInfo.setLicenseId(certificate.getLicenseId());
                    encryptionInfo.setStartUpCode(certificate.getStartUpCode());
                    encryptionInfo.setStartUpTimes(certificate.getStartUpTimes());
                    encryptionInfo.setCheckTimes(startUpCodeTimes);
                    //String encryptionInfoJson = Util.GSON.toJson(encryptionInfo);
                    String applyToken = null;
                    Boolean offlineModel = systemInfoDTO.getOfflineModel();
                    if (offlineModel ==null || !offlineModel){
                        encryptionInfo.setLicenseId(certificate.getLicenseId());
                        encryptionInfo.setProcessorId(systemHardwareDTO.getProcessorId());
                        encryptionInfo.setIdentifier(systemHardwareDTO.getIdentifier());
                        encryptionInfo.setSerialnumber(systemHardwareDTO.getSerialnumber());
                        encryptionInfo.setMacAddress(systemHardwareDTO.getMacAddress());
                        String encryptionInfoJson = com.dao.util.Util.GSON.toJson(encryptionInfo);
                        try {
                            applyToken = Base64.getEncoder().encodeToString(encryptionInfoJson.getBytes(StandardCharsets.UTF_8));
                        } catch (Exception e) {
                            e.printStackTrace();
                        }
                    }else {
                        String hideIndex = stringBuffer.substring(0, 2);
                        Integer startCode = certificate.getStartUpCode();
                        String licenseIdAndCode = licenseId + "_" + startCode;
                        rmsLogService.debug(null,"初始化离线模式证书[{}],id是[{}],启动码为[{}]",systemInfoDTO.getCompanyName(), licenseId, startCode);
                        //将startCode和liscenId以及启动次数转成64进制
                        String tenRadix = startCode + licenseId + encryptionInfo.getCheckTimes();
//                        String[] charMap = "0123456789abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ@#".split("");
                        String[] charMap = "23456789abcdefghjkmnpqrstuvwxyzABCDEFGHJKLMNOPQRSTUVWXYZ".split("");
//                        StringBuilder sb = new StringBuilder();
//                        long decimal = Long.parseLong(tenRadix);
//                        while (decimal > 0) {
//                            int index = (int) (decimal % 64);
//                            sb.append(charMap[index]);
//                            decimal = decimal / 64;
//                        }
//                        String to64Radix = sb.reverse().toString();
                        String to64Radix = generate64Radix(tenRadix, charMap);
                        rmsLogService.debug(null,"导入证书,转之前的验证码和启动次数[{}],转64进制结果[{}]",tenRadix,to64Radix);
                        applyToken = hideIndex + to64Radix;
                    }
                    
                    certificate.setToken(applyToken);
                    if (systemInfoDTO.getIsDeveloper() != null && systemInfoDTO.getIsDeveloper()){ //开发者证书，设置激活状态，不需要申请及激活码
                        certificate.setStatus(true);
                    }else if (!StringUtils.isEmpty(systemInfoDTO.getUsbDevice())){
                        Boolean readUsbInfo = this.getReadUsbInfo(systemInfoDTO.getUsbDevice());
                        commonSiteMemoryManager.setUsbDevice(readUsbInfo);
                        if (readUsbInfo){
                            certificate.setStatus(true);
                        }
                    } else if (!systemInfoDTO.isApplyOnReStart() && "TEST".equalsIgnoreCase(systemInfoDTO.getCertificateType().toString())) {
                        certificate.setStatus(true);
                    } else {
                        //启动完后调用一边获取启动码并验证
                        String startCode = this.getStartUpCode(certificate, certificate.getSystemInfoDTO(), null);
                        if (!StringUtils.isEmpty(startCode)){ //获取验证码并且验证成功
                            certificate.setStatus(true);
                        }
                    }
                } else { //授权时间到了，把licenseId变成空，回到授权的界面
                    systemInfoDTO.setLicenseId("");
                }
            }
        }else {
            certificate = new Verification();
            certificate.setSystemHardwareDTO(systemHardwareDTO);
//            int startUpCode = new Random().nextInt(9999);
//            certificate.setStartUpCode(startUpCode);
            String applyInfo = Util.GSON.toJson(certificate);
            rmsLogService.debug(null,applyInfo);
//            certificateService.createSystemInfoIndex(String.valueOf(startUpCode));
        }
        commonSiteMemoryManager.saveVerification(certificate);
        commonSiteMemoryManager.saveSystemInfoDTO(certificate.getSystemInfoDTO());
        verificationRepository.save(certificate);
    }

    public String generate64Radix(String tenRadix, String[] charMap){
        StringBuilder sb = new StringBuilder();
        long decimal = Long.parseLong(tenRadix);
        while (decimal > 0) {
            int index = (int) (decimal % 56);
            sb.append(charMap[index]);
            decimal = decimal / 56;
        }
        String to64Radix = sb.reverse().toString();
        return to64Radix;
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

    /**
     * 获取场景的翻译
     * @return
     */
    public Map<String, String> getSceneTranslate() {
        List<SupportScene> supportScenes = Arrays.asList(SupportScene.values());
        Map<String, String> sceneMap = new HashMap<>();
        String key = "platform.certificate.scene.";
        for (SupportScene supportScene : supportScenes){
            sceneMap.put(supportScene.getCode(), i18nService.getValueFromI18n(key+supportScene.getCode()));
        }
        return sceneMap;
    }

    /**
     * 校验所有的证书限制
     * @return
     */
//    public void checkAllLimit(VehicleStatusDTO vehicleStatusDTO, Integer siteQuantity, MatrixMap matrixMap, Integer mapQuantity) throws Exception {
//        SystemInfoDTO systemInfoDTO = commonSiteMemoryManager.getSystemInfoDTO();
//        //this.checkPdaUser();
//        this.checkLoginVehicle(vehicleStatusDTO);
//        this.checkSites(siteQuantity, systemInfoDTO);
//        this.checkMap(matrixMap, mapQuantity);
//    }

    /**
     * 获取证书启动码
     * @return
     */
    public String getStartUpCode(Verification verification, CertificateInfo systemInfoDTO, String userId){
        String token = verification.getToken();
        if (systemInfoDTO != null){
            String certificateUrl = systemInfoDTO.getCertificateUrl();
            if (StringUtils.isEmpty(certificateUrl)){
                certificateUrl = certificateService.getApplyUrl();
            }
            if(StringUtils.isEmpty(certificateUrl)){
                rmsLogService.debug(null,"证书申请启动码地址为空");
                return null;
            }
            String nameSpace = "/certificate/activeLicense?token=";
            String url = certificateUrl + nameSpace + token;
            try{
                ResponseEntity<String> responseEntity = restTemplate.getForEntity(url, String.class);
                String startCode = "";
                if (responseEntity.getBody() != null){
                    startCode = responseEntity.getBody();
                    rmsLogService.debug(null,"证书[{}]启动码是[{}]",systemInfoDTO.getCompanyName(),startCode);
                    Boolean checkResult = this.checkStartCode(verification,startCode);
//                    if (!checkResult){
//                        getStartUpCode();
//                    }
                    if (checkResult){
                        if (!StringUtils.isEmpty(userId)){
                            canNetworking.put(userId, true);
                        }
                        return startCode;
                    }
                    return null;
                }else {
                    return null;
                }
            }catch (Exception e){
                if (!StringUtils.isEmpty(userId)){
                    canNetworking.put(userId, false);
                }
                rmsLogService.debug(null, "获取启动码异常，原因[{}]",Util.getExceptionInfo(e));
                return null;
            }
        }
        return null;
    }

    public Boolean checkStartCode(Verification verification, String startUpCode){
        //Verification verification = commonSiteMemoryManager.getVerification();
        if (!StringUtils.isEmpty(startUpCode)){ //启动码一致同意授权
            if (startUpCode.equals(verification.getStartUpCode().toString())){
//                int startCode = (int) ((Math.random() * 9 + 1) * 100000);
//                verification.setStartUpCode(startCode);
                certificateService.createSystemInfoIndex(startUpCode);
                verification.setStatus(true);
                verificationRepository.save(verification);
                commonSiteMemoryManager.saveVerification(verification);

                //验证成功，保存进历史表
                VerificationCodeHistory verificationCodeHistory = new VerificationCodeHistory();
                verificationCodeHistory.setStartUpCode(verification.getStartUpCode());
                verificationCodeHistory.setLicenseId(verification.getLicenseId());
                verificationCodeHistory.setStatus(false);
                verificationCodeHistoryRepository.save(verificationCodeHistory);
                return true;
            }else{ //启动码不一致 重新生成一个启动码和token，重新请求证书系统
                EncryptionInfo encryptionInfo = new EncryptionInfo();
                encryptionInfo.setLicenseId(verification.getLicenseId());
                encryptionInfo.setStartUpCode(verification.getStartUpCode());
                encryptionInfo.setStartUpTimes(verification.getStartUpTimes());
                //验证次数改成从历史表读同一个启动码的次数
                Integer checkTimes = verificationCodeHistoryRepository.countByLicenseId(verification.getLicenseId());
                encryptionInfo.setCheckTimes(checkTimes);
                SystemHardwareDTO systemHardwareDTO = verification.getSystemHardwareDTO();
                encryptionInfo.setProcessorId(systemHardwareDTO.getProcessorId());
                encryptionInfo.setIdentifier(systemHardwareDTO.getIdentifier());
                encryptionInfo.setSerialnumber(systemHardwareDTO.getSerialnumber());
                encryptionInfo.setMacAddress(systemHardwareDTO.getMacAddress());
                String encryptionInfoJson = com.dao.util.Util.GSON.toJson(encryptionInfo);
                //String encryptionInfoJson = Util.GSON.toJson(encryptionInfo);
                String applyToken = null;
                try {
                    applyToken = Base64.getEncoder().encodeToString(encryptionInfoJson.getBytes(StandardCharsets.UTF_8));
                    //applyToken = RSAEncrypt.encrypt(encryptionInfoJson, RSAEncrypt.publicKey);
                } catch (Exception e) {
                    rmsLogService.error(null, "授权加密出错,原因:", com.dao.util.Util.getExceptionInfo(e));
                    e.printStackTrace();
                }
                CertificateInfo systemInfoDTO = verification.getSystemInfoDTO();
                //systemInfoDTO.setLicenseId("");
                commonSiteMemoryManager.saveSystemInfoDTO(systemInfoDTO);
                verification.setToken(applyToken);
                verificationRepository.save(verification);
                commonSiteMemoryManager.saveVerification(verification);
                rmsLogService.error(null, "启动码不一致");
                //return new ResponseEntity(new ResultDTO(ResultCode.FAILED.getCode(),  i18nService.getValueFromI18n("platform.certificate.startUpCodeError"), applyToken), HttpStatus.OK);
                return false;
            }
        }else {
            rmsLogService.debug(null,"验证启动码的时候，启动过码为空");
            return false;
        }
    }

    /**
     * 验证证书生效时间
     * @return
     * @throws Exception
     */
    public LimitValidationDTO checkEffectDay(CertificateInfo systemInfoDTO) throws Exception {
        //rmsLogService.debug(null,"开始校证书生效时间，证书信息:"+Util.GSON.toJson(systemInfoDTO));
        if(systemInfoDTO != null){
            rmsLogService.debug(null,"证书生效时间:"+Util.GSON.toJson(systemInfoDTO.getEffectDay()));

            if(systemInfoDTO.getEffectDay() != null){
                if(System.currentTimeMillis() < systemInfoDTO.getEffectDay()){
                    return new LimitValidationDTO(false, getMessage("platform.certificate.certificateNoEffect"));
                }
            }
        }
        if (null == systemInfoDTO) {
            return new LimitValidationDTO(false, getMessage(MessageConstant.PLATFORM_CERTIFICATE_NOAUTH));
        }
        return new LimitValidationDTO(true, null);
    }

    /**
     * 获取六位数启动码
     * @return
     */
    public String generateStartUpCode(){
        int startUpCode = (int) ((Math.random() * 9 + 1) * 100000);
        String code = String.valueOf(startUpCode);
        if (code.startsWith("0")){
            generateStartUpCode();
        }
        return code;
    }

    public Boolean getReadUsbInfo(String usbDevice){
        try {
            //String device = this.usbDevice;
            rmsLogService.debug(null, "读取usb设备[{}]", usbDevice);
            if (StringUtils.isEmpty(usbDevice)){
                return false;
            }
            boolean isReadUsb = CommandUtil.checkDevice(usbDevice);
            rmsLogService.debug(null, "读取usb设备结果[{}]", isReadUsb);
            return isReadUsb;
        } catch (Exception e) {
            rmsLogService.debug(null, "调用USB读取数据接口异常，原因[{}]", Util.getExceptionInfo(e));
            return false;
        }

    }

    /**
     * 校验验收日期
     *
     * @return
     */
    public LimitValidationDTO checkAcceptanceDay(CertificateInfo systemInfoDTO) throws Exception {
        if (null != systemInfoDTO) {
            if(systemInfoDTO.getAcceptanceDay() != null){
                long acceptanceTime = DateUtil.stringToLong(systemInfoDTO.getAcceptanceDay());
                if(-1 != acceptanceTime && System.currentTimeMillis() > acceptanceTime){
                    return new LimitValidationDTO(false, getMessage(MessageConstant.PLATFORM_CERTIFICATE_CERTIFICATE_OVER_ACCEPTANCE));
                }
            }
        }
        return new LimitValidationDTO(true, null);
    }

    /**
     * 校验地图数量和逻辑区数量、逻辑区点位和路线区数量
     * @param layout
     * @param mapQuantity
     * @return
     * @throws Exception
     */
    public LimitValidationDTO checkMap(Layout layout, int mapQuantity) throws Exception {
//        SystemInfoDTO systemInfoDTO = commonSiteMemoryManager.getSystemInfoDTO();
//        LimitValidationDTO limitValidationDTO = checkExpiryTime(systemInfoDTO);
//        if (null != limitValidationDTO && !limitValidationDTO.isValid()) {
//            return limitValidationDTO;
//        }
//        if (null != systemInfoDTO) {
//            if (null != systemInfoDTO.getMapLimit() && mapQuantity >= systemInfoDTO.getMapLimit().intValue()) {
//                return new LimitValidationDTO(false, getMessage(MessageConstant.PLATFORM_CERTIFICATE_MAP_MAPLIMIT, systemInfoDTO.getMapLimit()));
//            }
//            if (null != layout) {
//                Map<String,LogicMap> logicMaps = layout.getAreaList();
//                if (null != logicMaps) {
//                    if (null != systemInfoDTO.getLogicPerMapLimit() && logicMaps.size() > systemInfoDTO.getLogicPerMapLimit().intValue()) {
//                        return new LimitValidationDTO(false, getMessage(MessageConstant.PLATFORM_CERTIFICATE_MAP_LOGICPERMAPLIMIT, systemInfoDTO.getLogicPerMapLimit()));
//                    }
//                }
//            }
//        }
        return new LimitValidationDTO(true, null);
    }

    public LimitValidationDTO checkMap(MatrixMap matrixMap) throws Exception {
//        SystemInfoDTO systemInfoDTO = commonSiteMemoryManager.getSystemInfoDTO();
//        LimitValidationDTO limitValidationDTO = checkExpiryTime(systemInfoDTO);
//        if (null != limitValidationDTO && !limitValidationDTO.isValid()) {
//            return limitValidationDTO;
//        }
//        if (null != systemInfoDTO) {
//            if (null != systemInfoDTO.getScopePerLogicLimit() && null != matrixMap.getRouteMap() && matrixMap.getRouteMap().size() > systemInfoDTO.getScopePerLogicLimit().intValue()) {
//                return new LimitValidationDTO(false, getMessage(MessageConstant.PLATFORM_CERTIFICATE_MAP_SCOPEPERLOGICLIMIT, systemInfoDTO.getScopePerLogicLimit()));
//            }
//            if (null != matrixMap.getCellMap()){
//                long cellSize = matrixMap.getCellMap().values().stream().filter(cell -> cell.getDisabled() != null && !cell.getDisabled()).count();
//                if (null != systemInfoDTO.getCellsPerLogicLimit() && cellSize >= systemInfoDTO.getCellsPerLogicLimit().intValue()) {
//                    return new LimitValidationDTO(false, getMessage(MessageConstant.PLATFORM_CERTIFICATE_MAP_CELLSPERLOGICLIMIT, systemInfoDTO.getCellsPerLogicLimit()));
//                }
//            }
//        }
        return new LimitValidationDTO(true, null);
    }

    /**
     * 设备验证
     * @param deviceType
     * @return
     * @throws Exception
     */
    public LimitValidationDTO checkDevice(String deviceType) throws Exception{
        CertificateInfo systemInfoDTO = commonSiteMemoryManager.getSystemInfoDTO();
        LimitValidationDTO limitValidationDTO = checkExpiryTime(systemInfoDTO);
        if (null != limitValidationDTO && !limitValidationDTO.isValid()) {
            return limitValidationDTO;
        }
        if (null != systemInfoDTO && null != deviceType) {

            Map<String,DeviceLimitInfo> deviceLimitInfoMap = systemInfoDTO.getDeviceLimitInfoMap();
            if(deviceLimitInfoMap != null && deviceLimitInfoMap.containsKey(deviceType)){
                DeviceLimitInfo deviceLimitInfo = deviceLimitInfoMap.get(deviceType);
                if(deviceLimitInfo.getDeviceLimit() != null){
                    int quantity = 0;
                    for(DeviceEntity deviceEntity : GlobalMemory.deviceMap.values()){
                        if(deviceType.equals(deviceEntity.getDeviceTypeCode())){
                            quantity+=1;
                        }
                    }
                    if(quantity >= deviceLimitInfo.getDeviceLimit()){
                        return new LimitValidationDTO(false, getMessage(MessageConstant.PLATFORM_CERTIFICATE_TYPEVEHICLELIMIT, deviceLimitInfo.getDeviceType(), deviceLimitInfo.getDeviceLimit()));
                    }
                }
            }
        }
        return new LimitValidationDTO(true, null);
    }

    /**
     * 验证区域
     * @return
     * @throws Exception
     */
    public LimitValidationDTO checkRegions() throws Exception{
        CertificateInfo systemInfoDTO = commonSiteMemoryManager.getSystemInfoDTO();
//        String timeId = System.getProperty("user.timezone");
//        if (null != systemInfoDTO
//                && (CollectionUtils.isEmpty(systemInfoDTO.getLimitRegions()) || !systemInfoDTO.getLimitRegions().contains(timeId))) {
//            return new LimitValidationDTO(false, getMessage(MessageConstant.PLATFORM_CERTIFICATE_REGIONLIMIT, timeId));
//        }
        return new LimitValidationDTO(true, null);
    }

    /**
     * 验证语言
     * @return
     * @throws Exception
     */
    public LimitValidationDTO checkLanguage(String languageType) throws Exception{
        CertificateInfo systemInfoDTO = commonSiteMemoryManager.getSystemInfoDTO();
        LimitValidationDTO limitValidationDTO = checkExpiryTime(systemInfoDTO);
        if (null != limitValidationDTO && !limitValidationDTO.isValid()) {
            return limitValidationDTO;
        }
        if (null != languageType && null != systemInfoDTO
                && !CollectionUtils.isEmpty(systemInfoDTO.getLimitLanguages()) && !systemInfoDTO.getLimitLanguages().contains(languageType)) {
            return new LimitValidationDTO(false, getMessage(MessageConstant.PLATFORM_CERTIFICATE_LANGUAGELIMIT, languageType));
        }
        return new LimitValidationDTO(true, null);
    }

    public LimitValidationDTO checkUrls(String systemScene,String url,CertificateInfo systemInfoDTO) throws Exception{
//        if (systemScene != null && !systemScene.contains("rmp") && null != url && null != systemInfoDTO && !CollectionUtils.isEmpty(systemInfoDTO.getSystemAuths())) {
//            boolean flag = false;
//            for(SystemAuth systemAuth : systemInfoDTO.getSystemAuths()){
//                if(systemScene.equals(systemAuth.getCode()) && !CollectionUtils.isEmpty(systemAuth.getRoles()) && systemAuth.getRoles().contains(url)){
//                    flag = true;
//                    break;
//                }
//            }
//            if(!flag){
//                return new LimitValidationDTO(false, getMessage(MessageConstant.PLATFORM_CERTIFICATE_NOURLAUTH, url));
//            }
//        }
        return new LimitValidationDTO(true, null);
    }
}

