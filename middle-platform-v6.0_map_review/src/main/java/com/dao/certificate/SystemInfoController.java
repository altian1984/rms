package com.dao.certificate;

import com.dao.certificate.dto.LimitValidationDTO;
import com.dao.certificate.dto.ServerHardwareDTO;
import com.dao.certificate.dto.SystemHardwareDTO;
import com.dao.certificate.entity.*;
import com.dao.certificate.service.CertificateService;
import com.dao.certificate.service.SystemInfoService;
import com.dao.classloader.ProtectedProxy;
import com.dao.common.ResultCode;
import com.dao.common.exception.RMSException;
import com.dao.common.log.RMSLogService;
import com.dao.common.version.AppVersionDTO;
import com.dao.dto.base.ResultDTO;
import com.dao.interceptor.PassToken;
import com.dao.interceptor.UserThreadLocalManager;
import com.dao.memory.CommonSiteMemoryManager;
import com.dao.sso.constant.MessageConstant;
import com.dao.sso.entity.User;
import com.dao.translate.I18nService;
import com.dao.util.DateUtil;
import com.dao.util.RSAEncrypt;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections.CollectionUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestTemplate;
import oshi.SystemInfo;
import oshi.hardware.*;
import oshi.hardware.CentralProcessor.TickType;
import oshi.software.os.*;
import oshi.software.os.OperatingSystem.ProcessSort;
import oshi.util.FormatUtil;
import oshi.util.Util;

import java.io.UnsupportedEncodingException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.text.SimpleDateFormat;
import java.util.*;


/**
 * Java系统监控测试类
 * 系统授权部分
 */
@RestController
@Slf4j
@RequestMapping("/dao/certificate")
public class SystemInfoController {

    @Value("${highAvailable}")
    private Boolean highAvailable;

    @Value("${currentUrl}")
    private String currentUrl;

    private RMSLogService rmsLogService;

    @Autowired
    void initLog(RMSLogService rmsLogService) {
        rmsLogService.setLog(log);
        this.rmsLogService = rmsLogService;
    }

    @Autowired
    private SystemInfoService systemInfoService;

    @Autowired
    private CommonSiteMemoryManager commonSiteMemoryManager;


    @Autowired
    private VerificationRepository verificationRepository;

    @Autowired
    private CertificateService certificateService;

    @Autowired
    private I18nService i18nService;

    @Autowired
    private VerificationCodeHistoryRepository verificationCodeHistoryRepository;

    @Autowired
    private RestTemplate restTemplate;

    @Autowired
    private ProtectedProxy protectedProxy;

    private static void printComputerSystem(final ComputerSystem computerSystem) {
        System.out.println("manufacturer: " + computerSystem.getManufacturer());
        System.out.println("model: " + computerSystem.getModel());
        System.out.println("serialnumber: " + computerSystem.getSerialNumber());
        final Firmware firmware = computerSystem.getFirmware();
        System.out.println("firmware:");
        System.out.println("  manufacturer: " + firmware.getManufacturer());
        System.out.println("  name: " + firmware.getName());
        System.out.println("  description: " + firmware.getDescription());
        System.out.println("  version: " + firmware.getVersion());
        System.out.println("  release date: " + (firmware.getReleaseDate() == null ? "unknown"
                : firmware.getReleaseDate() == null ? "unknown" : FormatUtil.formatDate(firmware.getReleaseDate())));
        final Baseboard baseboard = computerSystem.getBaseboard();
        System.out.println("baseboard:");
        System.out.println("  manufacturer: " + baseboard.getManufacturer());
        System.out.println("  model: " + baseboard.getModel());
        System.out.println("  version: " + baseboard.getVersion());
        System.out.println("  serialnumber: " + baseboard.getSerialNumber());
    }

    private static void printProcessor(CentralProcessor processor) {
        System.out.println(processor);
        System.out.println(" " + processor.getPhysicalProcessorCount() + " physical CPU(s)");
        System.out.println(" " + processor.getLogicalProcessorCount() + " logical CPU(s)");
        System.out.println("Identifier: " + processor.getIdentifier());
        System.out.println("ProcessorID: " + processor.getProcessorID());
    }

    private static void printMemory(GlobalMemory memory) {
        System.out.println("以使用内存: " + FormatUtil.formatBytes(memory.getAvailable()) + "总共内存"
                + FormatUtil.formatBytes(memory.getTotal()));
        System.out.println("Swap used: " + FormatUtil.formatBytes(memory.getSwapUsed()) + "/"
                + FormatUtil.formatBytes(memory.getSwapTotal()));
    }

    private static void printCpu(CentralProcessor processor) {
        System.out.println("Uptime: " + FormatUtil.formatElapsedSecs(processor.getSystemUptime()));
        long[] prevTicks = processor.getSystemCpuLoadTicks();
        System.out.println("CPU, IOWait, and IRQ ticks @ 0 sec:" + Arrays.toString(prevTicks));
        // Wait a second...
        Util.sleep(1000);
        long[] ticks = processor.getSystemCpuLoadTicks();
        System.out.println("CPU, IOWait, and IRQ ticks @ 1 sec:" + Arrays.toString(ticks));
        long user = ticks[TickType.USER.getIndex()] - prevTicks[TickType.USER.getIndex()];
        long nice = ticks[TickType.NICE.getIndex()] - prevTicks[TickType.NICE.getIndex()];
        long sys = ticks[TickType.SYSTEM.getIndex()] - prevTicks[TickType.SYSTEM.getIndex()];
        long idle = ticks[TickType.IDLE.getIndex()] - prevTicks[TickType.IDLE.getIndex()];
        long iowait = ticks[TickType.IOWAIT.getIndex()] - prevTicks[TickType.IOWAIT.getIndex()];
        long irq = ticks[TickType.IRQ.getIndex()] - prevTicks[TickType.IRQ.getIndex()];
        long softirq = ticks[TickType.SOFTIRQ.getIndex()] - prevTicks[TickType.SOFTIRQ.getIndex()];
        long steal = ticks[TickType.STEAL.getIndex()] - prevTicks[TickType.STEAL.getIndex()];
        long totalCpu = user + nice + sys + idle + iowait + irq + softirq + steal;
        System.out.format(
                "User: %.1f%% Nice: %.1f%% System: %.1f%% Idle: %.1f%% IOwait: %.1f%% IRQ: %.1f%% SoftIRQ: %.1f%% Steal: %.1f%%%n",
                100d * user / totalCpu, 100d * nice / totalCpu, 100d * sys / totalCpu, 100d * idle / totalCpu,
                100d * iowait / totalCpu, 100d * irq / totalCpu, 100d * softirq / totalCpu, 100d * steal / totalCpu);
        System.out.format("CPU load: %.1f%% (counting ticks)%n", processor.getSystemCpuLoadBetweenTicks() * 100);
        System.out.format("CPU load: %.1f%% (OS MXBean)%n", processor.getSystemCpuLoad() * 100);
        double[] loadAverage = processor.getSystemLoadAverage(3);
        System.out.println("CPU load averages:" + (loadAverage[0] < 0 ? " N/A" : String.format(" %.2f", loadAverage[0]))
                + (loadAverage[1] < 0 ? " N/A" : String.format(" %.2f", loadAverage[1]))
                + (loadAverage[2] < 0 ? " N/A" : String.format(" %.2f", loadAverage[2])));
        // per core CPU
        StringBuilder procCpu = new StringBuilder("CPU load per processor:");
        double[] load = processor.getProcessorCpuLoadBetweenTicks();
        for (double avg : load) {
            procCpu.append(String.format(" %.1f%%", avg * 100));
        }
        System.out.println(procCpu.toString());
    }

    private static void printProcesses(OperatingSystem os, GlobalMemory memory) {
        System.out.println("Processes: " + os.getProcessCount() + ", Threads: " + os.getThreadCount());
        // Sort by highest CPU
        List<OSProcess> procs = Arrays.asList(os.getProcesses(5, ProcessSort.CPU));
        System.out.println("   PID  %CPU %MEM       VSZ       RSS Name");
        for (int i = 0; i < procs.size() && i < 5; i++) {
            OSProcess p = procs.get(i);
            System.out.format(" %5d %5.1f %4.1f %9s %9s %s%n", p.getProcessID(),
                    100d * (p.getKernelTime() + p.getUserTime()) / p.getUpTime(),
                    100d * p.getResidentSetSize() / memory.getTotal(), FormatUtil.formatBytes(p.getVirtualSize()),
                    FormatUtil.formatBytes(p.getResidentSetSize()), p.getName());
        }
    }

    private static void printSensors(Sensors sensors) {
        System.out.println("Sensors:");
        System.out.format(" CPU Temperature: %.1f°C%n", sensors.getCpuTemperature());
        System.out.println(" Fan Speeds: " + Arrays.toString(sensors.getFanSpeeds()));
        System.out.format(" CPU Voltage: %.1fV%n", sensors.getCpuVoltage());
    }

    private static void printPowerSources(PowerSource[] powerSources) {
        StringBuilder sb = new StringBuilder("Power: ");
        if (powerSources.length == 0) {
            sb.append("Unknown");
        } else {
            double timeRemaining = powerSources[0].getTimeRemaining();
            if (timeRemaining < -1d) {
                sb.append("Charging");
            } else if (timeRemaining < 0d) {
                sb.append("Calculating time remaining");
            } else {
                sb.append(String.format("%d:%02d remaining", (int) (timeRemaining / 3600),
                        (int) (timeRemaining / 60) % 60));
            }
        }
        for (PowerSource pSource : powerSources) {
            sb.append(String.format("%n %s @ %.1f%%", pSource.getName(), pSource.getRemainingCapacity() * 100d));
        }
        System.out.println(sb.toString());
    }

    private static void printDisks(HWDiskStore[] diskStores) {
        System.out.println("Disks:");
        for (HWDiskStore disk : diskStores) {
            boolean readwrite = disk.getReads() > 0 || disk.getWrites() > 0;
            System.out.format(" %s: (model: %s - S/N: %s) size: %s, reads: %s (%s), writes: %s (%s), xfer: %s ms%n",
                    disk.getName(), disk.getModel(), disk.getSerial(),
                    disk.getSize() > 0 ? FormatUtil.formatBytesDecimal(disk.getSize()) : "?",
                    readwrite ? disk.getReads() : "?", readwrite ? FormatUtil.formatBytes(disk.getReadBytes()) : "?",
                    readwrite ? disk.getWrites() : "?", readwrite ? FormatUtil.formatBytes(disk.getWriteBytes()) : "?",
                    readwrite ? disk.getTransferTime() : "?");
            HWPartition[] partitions = disk.getPartitions();
            if (partitions == null) {
                // TODO Remove when all OS's implemented
                continue;
            }
            for (HWPartition part : partitions) {
                System.out.format(" |-- %s: %s (%s) Maj:Min=%d:%d, size: %s%s%n", part.getIdentification(),
                        part.getName(), part.getType(), part.getMajor(), part.getMinor(),
                        FormatUtil.formatBytesDecimal(part.getSize()),
                        part.getMountPoint().isEmpty() ? "" : " @ " + part.getMountPoint());
            }
        }
    }

    private static void printFileSystem(FileSystem fileSystem) {
        System.out.println("File System:");
        System.out.format(" File Descriptors: %d/%d%n", fileSystem.getOpenFileDescriptors(),
                fileSystem.getMaxFileDescriptors());
        OSFileStore[] fsArray = fileSystem.getFileStores();
        for (OSFileStore fs : fsArray) {
            long usable = fs.getUsableSpace();
            long total = fs.getTotalSpace();
            System.out.format(
                    " %s (%s) [%s] %s of %s free (%.1f%%) is %s "
                            + (fs.getLogicalVolume() != null && fs.getLogicalVolume().length() > 0 ? "[%s]" : "%s")
                            + " and is mounted at %s%n",
                    fs.getName(), fs.getDescription().isEmpty() ? "file system" : fs.getDescription(), fs.getType(),
                    FormatUtil.formatBytes(usable), FormatUtil.formatBytes(fs.getTotalSpace()), 100d * usable / total,
                    fs.getVolume(), fs.getLogicalVolume(), fs.getMount());
        }
    }

    private static void printNetworkInterfaces(NetworkIF[] networkIFs) {
        System.out.println("Network interfaces:");
        for (NetworkIF net : networkIFs) {
            System.out.format(" Name: %s (%s)%n", net.getName(), net.getDisplayName());
            System.out.format("   MAC Address: %s %n", net.getMacaddr());
            System.out.format("   MTU: %s, Speed: %s %n", net.getMTU(), FormatUtil.formatValue(net.getSpeed(), "bps"));
            System.out.format("   IPv4: %s %n", Arrays.toString(net.getIPv4addr()));
            System.out.format("   IPv6: %s %n", Arrays.toString(net.getIPv6addr()));
            boolean hasData = net.getBytesRecv() > 0 || net.getBytesSent() > 0 || net.getPacketsRecv() > 0
                    || net.getPacketsSent() > 0;
            System.out.format("   Traffic: received %s/%s%s; transmitted %s/%s%s %n",
                    hasData ? net.getPacketsRecv() + " packets" : "?",
                    hasData ? FormatUtil.formatBytes(net.getBytesRecv()) : "?",
                    hasData ? " (" + net.getInErrors() + " err)" : "",
                    hasData ? net.getPacketsSent() + " packets" : "?",
                    hasData ? FormatUtil.formatBytes(net.getBytesSent()) : "?",
                    hasData ? " (" + net.getOutErrors() + " err)" : "");
        }
    }

    private static void printNetworkParameters(NetworkParams networkParams) {
        System.out.println("Network parameters:");
        System.out.format(" Host name: %s%n", networkParams.getHostName());
        System.out.format(" Domain name: %s%n", networkParams.getDomainName());
        System.out.format(" DNS servers: %s%n", Arrays.toString(networkParams.getDnsServers()));
        System.out.format(" IPv4 Gateway: %s%n", networkParams.getIpv4DefaultGateway());
        System.out.format(" IPv6 Gateway: %s%n", networkParams.getIpv6DefaultGateway());
    }

    private static void printDisplays(Display[] displays) {
        System.out.println("Displays:");
        int i = 0;
        for (Display display : displays) {
            System.out.println(" Display " + i + ":");
            System.out.println(display.toString());
            i++;
        }
    }

    private static void printUsbDevices(UsbDevice[] usbDevices) {
        System.out.println("USB Devices:");
        for (UsbDevice usbDevice : usbDevices) {
            System.out.println(usbDevice.toString());
        }
    }

    /**
     * 查询当前服务器的系统信息
     *
     * @return
     */
    @PassToken
    @RequestMapping(value = "/getApplyToken", method = RequestMethod.GET, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Map<String, String>> getApplyToken() throws Exception {
        List<String> applyTokens = new ArrayList<>();
        if(highAvailable == null){
            highAvailable = false;
        }
        rmsLogService.debug(null,"isHighAvailableDTO:"+highAvailable);
        if(highAvailable){
            //高可用环境
//            List<SystemHardwareDTO> systemHardwareDTOS = systemHardwareRepository.findAll();
//            for(SystemHardwareDTO systemHardwareDTO : systemHardwareDTOS){
//                String token = systemHardwareDTO.getApplyToken();
//                applyTokens.add(token);
//            }
        }else {
            SystemHardwareDTO systemHardwareDTO = new SystemHardwareDTO();
            SystemInfo si = new SystemInfo();
            HardwareAbstractionLayer hal = si.getHardware();
            OperatingSystem os = si.getOperatingSystem();
            ComputerSystem computerSystem = hal.getComputerSystem();
//            systemHardwareDTO.setManufacturer(computerSystem.getManufacturer());
//            systemHardwareDTO.setModel(computerSystem.getModel());
            systemHardwareDTO.setSerialnumber(computerSystem.getSerialNumber());

            System.out.println("manufacturer: " + computerSystem.getManufacturer());
            System.out.println("model: " + computerSystem.getModel());
            System.out.println("serialnumber: " + computerSystem.getSerialNumber());

            CentralProcessor processor = hal.getProcessor();
            System.out.println("Identifier: " + processor.getIdentifier());
            System.out.println("ProcessorID: " + processor.getProcessorID());
            systemHardwareDTO.setIdentifier(processor.getIdentifier());
            systemHardwareDTO.setProcessorId(processor.getProcessorID());

            String applyInfo = com.dao.util.Util.GSON.toJson(systemHardwareDTO);
            String token = RSAEncrypt.encrypt(applyInfo, RSAEncrypt.publicKey);
            applyTokens.add(token);
        }
        String applyToken = com.dao.util.Util.GSON.toJson(applyTokens);
        rmsLogService.debug(null,"applyToken:"+applyToken);
//        try {
//
//            HWDiskStore[] diskStores = hal.getDiskStores();
//            if (null != diskStores && diskStores.length > 0) {
//                List<String> diskModels = new ArrayList<>();
//                for (HWDiskStore disk : diskStores) {
////                System.out.format(" %s: (model: %s - S/N: %s) size: %s, reads: %s (%s), writes: %s (%s), xfer: %s ms%n",
////                        disk.getModel());
//                    diskModels.add(disk.getModel());
//
//                }
//                systemInfoDTO.setDiskModels(diskModels);
//            }
//        } catch (Exception e) {
//            System.out.println("Get Dist info failed. ");
//        }
        StringBuffer stringBuffer = new StringBuffer();
        if(!CollectionUtils.isEmpty(applyTokens)){
            Integer subNum = 20/applyTokens.size();
            for(String token : applyTokens){
                String subToken = token.substring(0, subNum);
                stringBuffer.append(subToken);
            }
        }
        String indexName = stringBuffer.toString();
//        String indexName = "";
//        if (applyToken.length() > 30) {
//            indexName = applyToken.substring(6, 26);
//        } else {
//            indexName = applyToken;
//        }
//        Date date = new Date();
//        SimpleDateFormat formatter = new SimpleDateFormat("yyyy-MM-dd");
//        System.out.println(formatter.format(date));
//        Calendar c = Calendar.getInstance();
//        c.setTime(date);
//        c.add(Calendar.YEAR, 1);
//        System.out.println(formatter.format(c.getTime()));
//
//

//        long applyTime = SY

        Map<String, String> applyTokenMap = new HashMap<>();
        if (certificateService.createSystemInfoIndex(indexName)) {
            //ssoService.resetSSOSystemInfoMemory();
            applyTokenMap.put("applyToken", applyToken);
        }
        rmsLogService.debug(null,"applyTokenMap:"+applyTokenMap.toString());
        return new ResponseEntity<Map<String, String>>(applyTokenMap, HttpStatus.OK);
    }

    /**
     * 导入已经获得的证书
     *
     * @return
     */
    @PassToken
    @RequestMapping(value = "/active", method = RequestMethod.POST, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<String> activeCertificate(@RequestBody Certificate certificate) throws Exception {
        //客户在第一次导入证书进入系统，会生成一个token，让用户调用授权系统进行证书激活，该token包含证书的licenseId，以及启动的服务信息还有证书信息
        try {
            User user = UserThreadLocalManager.getUser();
            String userId = null;
            if (user != null){
                userId = user.getId();
            }
            if (null != certificate && !CollectionUtils.isEmpty(certificate.getCertificate())) {
                //判断当前上传的证书和之前的证书id是不是一样
                String systemInfoJson = certificate.getCertificate().get(0);
                String applyInfo = RSAEncrypt.decrypt(systemInfoJson, RSAEncrypt.privateCertificateKey);
                CertificateInfo systemInfoDTO = com.dao.util.Util.GSON.fromJson(applyInfo, CertificateInfo.class);
                List<Verification> allVerification = verificationRepository.findAll();
                String licenseId = systemInfoDTO.getLicenseId();
                //判断是不是usb模式，并且有没有读到usb信息
                String usbDevice = systemInfoDTO.getUsbDevice();
                if (!StringUtils.isEmpty(usbDevice)){
                    Boolean readUsbInfo = systemInfoService.getReadUsbInfo(usbDevice);
                    commonSiteMemoryManager.setUsbDevice(readUsbInfo);
//                    if (!readUsbInfo){ //没有读到usb信息返回信息跳到获取验证码页面
//                        ResultDTO resultDTO = new ResultDTO();
//                        resultDTO.setCode("0");
//                        Map<String,String> map = new HashMap<>();
//                        resultDTO.setMessage(i18nService.getValueFromI18n("platform.certificate." + MessageConstant.NO_READUSB_REUPLOAD));
//                        map.put("certificateCode", "1002"); //1001没有证书，需要上传证书 1002有证书，需要重新获取激活码
//                        resultDTO.setData(map);
//                        return new ResponseEntity(resultDTO, HttpStatus.OK);
//                    }
                }
                if(!CollectionUtils.isEmpty(allVerification)){
                    Verification oldVerification = allVerification.get(0);
                    //硬件信息
                    Verification verification = commonSiteMemoryManager.getVerification();
                    SystemHardwareDTO systemHardwareDTO = verification.getSystemHardwareDTO();
                    //删除老证书的信息
                    verificationRepository.deleteAll();
                    //把获取启动码的记录表删掉
                    verificationCodeHistoryRepository.deleteAll();
                    //把新证书保存进数据库和内存
                    Verification newVerification = new Verification();
                    newVerification.setLicenseId(licenseId);
                    newVerification.setSystemInfoDTO(systemInfoDTO);
                    newVerification.setSystemHardwareDTO(systemHardwareDTO);
                    //int startUpCode = (int) ((Math.random() * 9 + 1) * 100000);
                    String startUpCode = systemInfoService.generateStartUpCode();
                    newVerification.setStartUpCode(Integer.parseInt(startUpCode));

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
                    //生成token
                    EncryptionInfo encryptionInfo = new EncryptionInfo();
                    encryptionInfo.setLicenseId(newVerification.getLicenseId());
                    encryptionInfo.setStartUpCode(newVerification.getStartUpCode());
                    String applyToken = null;
                    Boolean offlineModel = systemInfoDTO.getOfflineModel();
                    if (offlineModel == null || !offlineModel){ //能上网把信息都塞进token
                        encryptionInfo.setLicenseId(newVerification.getLicenseId());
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

                    }else { //不能上网塞数据库index和启动码还有验证次数
                        String hideIndex = stringBuffer.substring(0, 2);
                        Integer startCode = newVerification.getStartUpCode();
                        String licenseIdAndCode = licenseId + "_" + startCode;
                        rmsLogService.debug(null,"证书[{}],id是[{}],启动码为[{}]",systemInfoDTO.getCompanyName(), licenseId, startCode);
                        //将startCode和liscenId以及启动次数转成64进制
                        String tenRadix = startCode + licenseId + encryptionInfo.getCheckTimes();
//                        String[] charMap = "0123456789abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ@#".split("");
                        String[] charMap = "23456789abcdefghjkmnpqrstuvwxyzABCDEFGHJKLMNOPQRSTUVWXYZ".split("");
                        String to64Radix = systemInfoService.generate64Radix(tenRadix, charMap);
//                        StringBuilder sb = new StringBuilder();
//                        long decimal = Long.parseLong(tenRadix);
//                        while (decimal > 0) {
//                            int index = (int) (decimal % 64);
//                            sb.append(charMap[index]);
//                            decimal = decimal / 64;
//                        }
//                        String to64Radix = sb.reverse().toString();
                        rmsLogService.debug(null,"导入证书,转之前的验证码和启动次数[{}],转64进制结果[{}]",tenRadix,to64Radix);
                        applyToken = hideIndex + to64Radix;
                    }
                    //encryptionInfo.setStartUpTimes(verification.getStartUpTimes());
                    //encryptionInfo.setCheckTimes(verification.getCheckTimes());
                    newVerification.setToken(applyToken);
                    certificateService.createSystemInfoIndex(indexName);
                    if (null != systemInfoDTO.getAcceptanceDay()) {
                        newVerification.setAcceptanceDay(systemInfoDTO.getAcceptanceDay());
                    }
                    if (null != oldVerification.getAcceptanceDay()) {
                        if (null == newVerification.getAcceptanceDay()) {
                            newVerification.setAcceptanceDay(oldVerification.getAcceptanceDay());
                        } else {
                            long oldAcceptanceDay = DateUtil.stringToLong(oldVerification.getAcceptanceDay());
                            long newAcceptanceDay = DateUtil.stringToLong(newVerification.getAcceptanceDay());
                            if (oldAcceptanceDay > newAcceptanceDay) {
                                newVerification.setAcceptanceDay(oldVerification.getAcceptanceDay());
                            }
                        }
                    }
                    verificationRepository.save(newVerification);
                    //内存信息干掉
                    commonSiteMemoryManager.removeSystemInfoDTO();
                    systemInfoDTO.setAcceptanceDay(newVerification.getAcceptanceDay());
                    commonSiteMemoryManager.saveSystemInfoDTO(systemInfoDTO);
                    commonSiteMemoryManager.saveVerification(newVerification);
                    //导入进系统后验证启动码是否一致
                    systemInfoService.getStartUpCode(newVerification, systemInfoDTO, userId);
                    return new ResponseEntity(applyToken, HttpStatus.OK);
                }else { //数据库不存在直接导入
                    SystemHardwareDTO systemHardwareDTO = new SystemHardwareDTO();
                    SystemInfo si = new SystemInfo();
                    HardwareAbstractionLayer hal = si.getHardware();

                    ComputerSystem computerSystem = hal.getComputerSystem();
                    systemHardwareDTO.setSerialnumber(computerSystem.getSerialNumber());
                    CentralProcessor processor = hal.getProcessor();
                    systemHardwareDTO.setIdentifier(processor.getIdentifier());
                    systemHardwareDTO.setProcessorId(processor.getProcessorID());
                    String localMacAddress = systemInfoService.getLocalMacAddress();
                    systemHardwareDTO.setMacAddress(localMacAddress);

                    Verification newVerification = new Verification();
                    newVerification.setLicenseId(licenseId);
                    newVerification.setSystemInfoDTO(systemInfoDTO);
                    newVerification.setStatus(false);
                    newVerification.setSystemHardwareDTO(systemHardwareDTO);
                    //int startUpCode = (int) ((Math.random() * 9 + 1) * 100000);
                    String startUpCode = systemInfoService.generateStartUpCode();
                    newVerification.setStartUpCode(Integer.parseInt(startUpCode));
                    //certificateService.createSystemInfoIndex(String.valueOf(startUpCode));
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
                    //生成token
                    EncryptionInfo encryptionInfo = new EncryptionInfo();
                    encryptionInfo.setIndex(indexName);
                    encryptionInfo.setStartUpCode(newVerification.getStartUpCode());
                    //encryptionInfo.setStartUpTimes(verification.getStartUpTimes());
                    //encryptionInfo.setCheckTimes(verification.getCheckTimes());
                    String applyToken = null;
                    Boolean offlineModel = systemInfoDTO.getOfflineModel();
                    if (offlineModel == null || !offlineModel){ //手机或者电脑能连外网
                        encryptionInfo.setLicenseId(newVerification.getLicenseId());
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
                        Integer startCode = newVerification.getStartUpCode();
                        String licenseIdAndCode = licenseId + "_" + startCode;
                        rmsLogService.debug(null,"证书[{}]第一次导入,id是[{}],启动码为[{}]",systemInfoDTO.getCompanyName(), licenseId, startCode);
                        //将startCode和liscenId以及启动次数转成64进制
                        String tenRadix = startCode + licenseId + encryptionInfo.getCheckTimes();
//                        String[] charMap = "0123456789abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ@#".split("");
                        String[] charMap = "23456789abcdefghjkmnpqrstuvwxyzABCDEFGHJKLMNOPQRSTUVWXYZ".split("");
                        String to64Radix = systemInfoService.generate64Radix(tenRadix, charMap);
//                        StringBuilder sb = new StringBuilder();
//                        long decimal = Long.parseLong(tenRadix);
//                        while (decimal > 0) {
//                            int index = (int) (decimal % 64);
//                            sb.append(charMap[index]);
//                            decimal = decimal / 64;
//                        }
//                        String to64Radix = sb.reverse().toString();
                        rmsLogService.debug(null,"导入证书,转之前的验证码和启动次数[{}],转64进制结果[{}]",tenRadix,to64Radix);
                        applyToken = hideIndex + to64Radix;
                    }
                    newVerification.setToken(applyToken);
                    if (null != systemInfoDTO.getAcceptanceDay()) {
                        newVerification.setAcceptanceDay(systemInfoDTO.getAcceptanceDay());
                    }
                    verificationRepository.save(newVerification);
                    //内存信息干掉
                    commonSiteMemoryManager.removeSystemInfoDTO();
                    systemInfoDTO.setAcceptanceDay(newVerification.getAcceptanceDay());
                    commonSiteMemoryManager.saveSystemInfoDTO(systemInfoDTO);
                    commonSiteMemoryManager.saveVerification(newVerification);
                    //导入进系统后验证启动码是否一致
                    systemInfoService.getStartUpCode(newVerification, systemInfoDTO, userId);
                    return new ResponseEntity(applyToken, HttpStatus.OK);
                }
            } else {
//                ResultDTO resultDTO = new ResultDTO(ResultCode.FAILED.getCode(), systemInfoService.getMessage("coordinator.certificate.invalid"));
//                return new ResponseEntity(resultDTO, HttpStatus.OK);
                throw new RMSException(ResultCode.FAILED.getCode(), systemInfoService.getMessage("platform.certificate.invalid"));
            }
        }catch (Exception e){
            e.printStackTrace();
            rmsLogService.error(null,"激活证书失败,原因[{}]", com.dao.util.Util.getExceptionInfo(e));
            throw new RMSException(ResultCode.FAILED.getCode(), com.dao.translate.MessageConstant.PLATFORM_EXCEPTION_API_ERROR);
        }
    }

    /**
     * 查询是否导入证书
     *
     * @return
     */
    @RequestMapping(value = "/getCertificateStatus", method = RequestMethod.GET, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Boolean> getCertificateStatus() throws Exception {
        return new ResponseEntity(systemInfoService.getCertificateStatus(), HttpStatus.OK);
    }

    /**
     * 查询证书
     *
     * @return
     */
    @RequestMapping(value = "/getCertificate", method = RequestMethod.GET, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Certificate> getCertificate() throws Exception {
        return new ResponseEntity(systemInfoService.getCertificate(), HttpStatus.OK);
    }

    /**
     * 校验site数量是否超过授权证书限制
     *
     * @return
     */
    @RequestMapping(value = "/checkSiteQuantity", method = RequestMethod.GET, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<String> checkSiteQuantity(@RequestParam Integer siteQuantity) throws Exception {

        if (null == siteQuantity) {
            siteQuantity = 0;
        }
        //SystemInfoDTO systemInfoDTO = systemInfoService.getSystemInfoDTO();
        CertificateInfo systemInfoDTO = commonSiteMemoryManager.getSystemInfoDTO();
        LimitValidationDTO limitValidationDTO = systemInfoService.checkSites(siteQuantity, systemInfoDTO);

        return new ResponseEntity(limitValidationDTO.getMessage(), HttpStatus.OK);
    }

    /**
     * 校验管理员类型是否超过授权证书限制
     *
     * @return
     */
    @RequestMapping(value = "/checkAdminType", method = RequestMethod.GET, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<String> checkAdminType(@RequestParam Integer level) throws Exception {

        if (null == level) {
            level = 1;
        }
        //SystemInfoDTO systemInfoDTO = systemInfoService.getSystemInfoDTO();
        CertificateInfo systemInfoDTO = commonSiteMemoryManager.getSystemInfoDTO();
        LimitValidationDTO limitValidationDTO = systemInfoService.checkAdminType(level, systemInfoDTO);

        return new ResponseEntity(limitValidationDTO.getMessage(), HttpStatus.OK);
    }

    public static void main(String[] args) {
        RMSLogService rmsLogService = new RMSLogService();
        rmsLogService.setLog(log);
        String str = "Qwer1234";
        String result = getSHA256StrJava(str);
        System.out.println("result:" + result);
        Date date = new Date();
        SimpleDateFormat formatter = new SimpleDateFormat("yyyy-MM-dd");
        System.out.println(formatter.format(date));

        Calendar c = Calendar.getInstance();
        c.setTime(date);
        c.add(Calendar.YEAR, 1);
        System.out.println(formatter.format(c.getTime()));
        
        rmsLogService.info(null,"Initializing System...");
        
        SystemInfo si = new SystemInfo();
        HardwareAbstractionLayer hal = si.getHardware();
        OperatingSystem os = si.getOperatingSystem();
        System.out.println(os);
        
        rmsLogService.info(null,"Checking computer system...");
        
        printComputerSystem(hal.getComputerSystem());
        
        rmsLogService.info(null,"Checking Processor...");
        
        printProcessor(hal.getProcessor());
        
        rmsLogService.info(null,"Checking Memory...");
        
        printMemory(hal.getMemory());
        
        rmsLogService.info(null,"Checking CPU...");
        
        printCpu(hal.getProcessor());
        
        rmsLogService.info(null,"Checking Processes...");
        
        printProcesses(os, hal.getMemory());
        
        rmsLogService.info(null,"Checking Sensors...");
        
        printSensors(hal.getSensors());

        rmsLogService.info(null,"Checking Power sources...");

        printPowerSources(hal.getPowerSources());
        
        rmsLogService.info(null,"Checking Disks...");
        
        printDisks(hal.getDiskStores());
        
        rmsLogService.info(null,"Checking File System...");
        
        printFileSystem(os.getFileSystem());
        
        rmsLogService.info(null,"Checking Network interfaces...");
        
        printNetworkInterfaces(hal.getNetworkIFs());
        
        rmsLogService.info(null,"Checking Network parameterss...");
        
        printNetworkParameters(os.getNetworkParams());
        // hardware: displays
        
        rmsLogService.info(null,"Checking Displays...");
        
        printDisplays(hal.getDisplays());
        // hardware: USB devices
        
        rmsLogService.info(null,"Checking USB Devices...");
        
        printUsbDevices(hal.getUsbDevices(true));
    }

    public static String getSHA256StrJava(String str) {
        MessageDigest messageDigest;
        String encodeStr = "";
        try {
            messageDigest = MessageDigest.getInstance("SHA-256");
            messageDigest.update(str.getBytes("UTF-8"));
            encodeStr = byte2Hex(messageDigest.digest());
        } catch (NoSuchAlgorithmException e) {
            e.printStackTrace();
        } catch (UnsupportedEncodingException e) {
            e.printStackTrace();
        }
        return encodeStr;
    }

    private static String byte2Hex(byte[] bytes) {
        StringBuffer stringBuffer = new StringBuffer();
        String temp = null;
        for (int i = 0; i < bytes.length; i++) {
            temp = Integer.toHexString(bytes[i] & 0xFF);
            if (temp.length() == 1) {
                stringBuffer.append("0");
            }
            stringBuffer.append(temp);
        }
        return stringBuffer.toString();
    }


    /**
     * 获取授权信息
     * @return
     */
    @PassToken
    @RequestMapping(value = "/getSystemInfo", method = RequestMethod.GET, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<CertificateInfo> getSystemInfo(){
        CertificateInfo systemInfoDTO = commonSiteMemoryManager.getSystemInfoDTO();
//        try {
//            systemInfoDTO = systemInfoService.getSystemInfoDTO();
//        } catch (Exception e) {
//            e.printStackTrace();
//            throw new RMSException(ResultCode.FAILED.getCode(),"获取信息失败:"+com.dao.util.Util.getExceptionInfo(e),com.dao.util.Util.getExceptionInfo(e)) ;
//        }
        if (systemInfoDTO == null){
            systemInfoDTO = new CertificateInfo();
            systemInfoDTO.setLicenseId("");
        }
        ResultDTO resultDTO = new ResultDTO();
        resultDTO.setCode(ResultCode.SUCCESS.getCode());
        resultDTO.setMessage(MessageConstant.SUCCESS);
        resultDTO.setData(systemInfoDTO);
        return new ResponseEntity(resultDTO, HttpStatus.OK);
    }


//    /**
//     * 获取token
//     * @param certificate
//     * @return
//     */
//    @PassToken
//    @RequestMapping(value = "/getToken", method = RequestMethod.POST, produces = MediaType.APPLICATION_JSON_VALUE)
//    public ResponseEntity getToken(@RequestBody Certificate certificate){
//        try {
//            if (certificate != null && !CollectionUtils.isEmpty(certificate.getCertificate())) {
//                String applyInfo = RSAEncrypt.decrypt(certificate.getCertificate().get(0), RSAEncrypt.privateCertificateKey);
//                SystemInfoDTO license = com.dao.util.Util.GSON.fromJson(applyInfo, SystemInfoDTO.class);
//                systemInfoDTO = license;
//                verification.setLicenseId(license.getLicenseId());
//                SystemHardwareDTO systemHardware = verification.getSystemHardwareDTO();
//                //systemHardware.setApplyToken(null);
//                int startUpCode = new Random().nextInt(9999);
//                verification.setStartUpCode(startUpCode);
//                String verificationInfo = com.dao.util.Util.GSON.toJson(verification);
//                String applyToken = RSAEncrypt.encrypt(verificationInfo, RSAEncrypt.publicKey);
//                //systemHardware.setApplyToken(applyToken);
////                List<SystemHardwareDTO> systemHardwareDTOS = systemHardwareRepository.findAll();
////                SystemHardwareDTO systemHardwareDTO = systemHardwareDTOS.get(0);
////                systemHardwareDTO.setApplyToken(applyToken);
////                systemHardwareRepository.save(systemHardwareDTO);
//                return new ResponseEntity(applyToken, HttpStatus.OK);
//            }
//        } catch (Exception e) {
//            e.printStackTrace();
//        }
//        return new ResponseEntity(null, HttpStatus.OK);
//    }

    /**
     * 获取授权系统的启动码
     * @param ipPort
     * @param token
     * @return
     */
    @PassToken
    @RequestMapping(value = "/getStartUpCode", method = RequestMethod.GET, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<ResultDTO> getStartUpCode(@RequestParam String ipPort, @RequestParam String token){
        String nameSpace = "/certificate/activeLicense?token=";
        String url = ipPort + nameSpace + token;
        ResponseEntity<String> responseEntity = restTemplate.getForEntity(url, String.class);
        String result = "";
        if (responseEntity.getBody() != null){
            result = responseEntity.getBody();
        }else {
            result = responseEntity.getStatusCode().toString();
        }
        return new ResponseEntity(result, HttpStatus.OK);
    }

    /**
     * 校验输入的启动码和内存的启动码是否一致
     * @return
     */
    @PassToken
    @RequestMapping(value = "/checkStartUpCode", method = RequestMethod.GET, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<ResultDTO> checkStartUpCode(@RequestParam String startUpCode){

        Verification verification = commonSiteMemoryManager.getVerification();
        if (!StringUtils.isEmpty(startUpCode)){ //启动码一致同意授权
            if (startUpCode.equals(verification.getStartUpCode().toString())){
//                int startCode = (int) ((Math.random() * 9 + 1) * 100000);
//                verification.setStartUpCode(startCode);
                String token = verification.getToken();
                StringBuffer stringBuffer = new StringBuffer();
                if(!StringUtils.isEmpty(token)){
                    String subToken = token.substring(0, 6);
                    stringBuffer.append(subToken);
                }
                String indexName = stringBuffer.toString();
                certificateService.createSystemInfoIndex(indexName);
                verification.setStatus(true);
                verificationRepository.save(verification);
                commonSiteMemoryManager.saveVerification(verification);

                //验证成功，保存进历史表
                VerificationCodeHistory verificationCodeHistory = new VerificationCodeHistory();
                verificationCodeHistory.setStartUpCode(verification.getStartUpCode());
                verificationCodeHistory.setLicenseId(verification.getLicenseId());
                verificationCodeHistory.setStatus(false);
                verificationCodeHistoryRepository.save(verificationCodeHistory);
                ResultDTO resultDTO = new ResultDTO(ResultCode.SUCCESS.getCode(), systemInfoService.getMessage("platform.certificate.success"));
                return new ResponseEntity(resultDTO, HttpStatus.OK);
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
                return new ResponseEntity(new ResultDTO(ResultCode.FAILED.getCode(),  i18nService.getValueFromI18n("platform.certificate.startUpCodeError"), applyToken), HttpStatus.OK);
            }

        }
        ResultDTO resultDTO = new ResultDTO(ResultCode.FAILED.getCode(), systemInfoService.getMessage("platform.certificate.startUpCodeError"));
        return new ResponseEntity(resultDTO, HttpStatus.OK);
    }

    /**
     * 校验输入的启动码和内存的启动码是否一致
     * @return
     */
    @PassToken
    @RequestMapping(value = "/getAppVersion", method = RequestMethod.GET, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Map<String, AppVersionDTO>> getAppVersion(){
        Map<String, AppVersionDTO> versionDTOMap = commonSiteMemoryManager.getVersion();
        return new ResponseEntity(versionDTOMap, HttpStatus.OK);
    }

    /**
     * 获取系统是否授权
     * @return
     */
    @PassToken
    @RequestMapping(value = "/getSystemCertificate", method = RequestMethod.GET, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Verification> getSystemCertificate(){
        Verification verification = commonSiteMemoryManager.getVerification();
        if (verification != null){
            CertificateInfo systemInfoDTO = verification.getSystemInfoDTO();
            if(systemInfoDTO != null && !StringUtils.isEmpty(systemInfoDTO.getUsbDevice())){
                Boolean usbDevice = commonSiteMemoryManager.getUsbDevice();
                verification.setReadUsbDevice(usbDevice);
            }
        }
        return new ResponseEntity<>(verification, HttpStatus.OK);
    }

    /**
     * 获取场景的翻译
     * @return
     */
    @RequestMapping(value = "/getSceneTranslate", method = RequestMethod.GET, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<ResultDTO> getSceneTranslate(){
        Map<String, String> sceneTranslate = systemInfoService.getSceneTranslate();
        ResultDTO resultDTO = new ResultDTO();
        resultDTO.setCode(ResultCode.SUCCESS.getCode());
        resultDTO.setMessage(HttpStatus.OK.toString());
        resultDTO.setData(sceneTranslate);
        return new ResponseEntity<>(resultDTO, HttpStatus.OK);
    }

    /**
     * 保存验证证书的url地址
     * @param url
     * @return
     */
    @PassToken
    @GetMapping(value = "/saveApplyUrl", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<ApplyCertificateURL> saveApplyUrl(@RequestParam String url){
        ApplyCertificateURL result = certificateService.saveApplyUrl(url);
        return new ResponseEntity<>(result, HttpStatus.OK);
    }

    /**
     * 获取验证证书的url地址
     * @return
     */
    @PassToken
    @GetMapping(value = "/getApplyUrl", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<String> getApplyUrl(){
        String applyUrl = certificateService.getApplyUrl();
        return new ResponseEntity<>(applyUrl, HttpStatus.OK);
    }


    @PassToken
    @GetMapping(value = "/checkUsbDevice", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<ResultDTO> checkUsbDevice(){
        CertificateInfo systemInfoDTO = commonSiteMemoryManager.getSystemInfoDTO();
        Boolean hasUsb = false;
        if (systemInfoDTO != null){
            String usbDevice = systemInfoDTO.getUsbDevice();
            if (!StringUtils.isEmpty(usbDevice)){
                Boolean readUsbInfo = systemInfoService.getReadUsbInfo(usbDevice);
                commonSiteMemoryManager.setUsbDevice(readUsbInfo);
                hasUsb = readUsbInfo;
            }
        }
        ResultDTO resultDTO = new ResultDTO();
        resultDTO.setCode(ResultCode.SUCCESS.getCode());
        resultDTO.setMessage(HttpStatus.OK.toString());
        Map<String,Boolean> readUsbMap = new HashMap<>();
        readUsbMap.put("isReadUsb", hasUsb);
        resultDTO.setData(readUsbMap);
        return new ResponseEntity<>(resultDTO, HttpStatus.OK);
    }

    @PostMapping(value = "/expandAcceptanceDay", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<ResultDTO> expandAcceptanceDay(@RequestBody Map<String, String> acceptanceCodeMap){
        CertificateInfo systemInfoDTO = commonSiteMemoryManager.getSystemInfoDTO();
        String acceptanceDay = null;
        if (systemInfoDTO != null && null != systemInfoDTO.getLicenseId() && null != acceptanceCodeMap && acceptanceCodeMap.containsKey("acceptanceCode")){
            String acceptanceCode = acceptanceCodeMap.get("acceptanceCode");
            if (null != acceptanceCode && !acceptanceCode.isEmpty() && systemInfoDTO.getLicenseId().length() >= 4) {
                String license = protectedProxy.getLicenseFromCode(acceptanceCode);
                String sublicense = systemInfoDTO.getLicenseId().substring(systemInfoDTO.getLicenseId().length()-4);
                if (sublicense.equalsIgnoreCase(license)) {
                    acceptanceDay = protectedProxy.getDateFromCode(acceptanceCode);
                    systemInfoDTO.setAcceptanceDay(acceptanceDay);
                    Verification verification = verificationRepository.findById(systemInfoDTO.getLicenseId()).get();
                    verification.setAcceptanceDay(acceptanceDay);
                    verificationRepository.save(verification);
                    //内存信息干掉
                    commonSiteMemoryManager.saveVerification(verification);
                }
            }
        }

        ResultDTO resultDTO = new ResultDTO();
        if (null == acceptanceDay) {
            resultDTO.setCode(ResultCode.FAILED.getCode());
            resultDTO.setMessage(HttpStatus.OK.toString());
            Map<String,String> readUsbMap = new HashMap<>();
            readUsbMap.put("acceptanceDay", acceptanceDay);
            resultDTO.setData(readUsbMap);
        } else {
            resultDTO.setCode(ResultCode.SUCCESS.getCode());
            resultDTO.setMessage(HttpStatus.OK.toString());
            Map<String,String> readUsbMap = new HashMap<>();
            readUsbMap.put("acceptanceDay", acceptanceDay);
            resultDTO.setData(readUsbMap);
        }

        return new ResponseEntity<>(resultDTO, HttpStatus.OK);
    }

    @GetMapping("/getServerHardware")
    public ResponseEntity<ServerHardwareDTO> getServerHardware(){
        ServerHardwareDTO serverHardwareDTO = new ServerHardwareDTO();
        SystemInfo si = new SystemInfo();
        HardwareAbstractionLayer hal = si.getHardware();
        GlobalMemory globalMemory = hal.getMemory();
        serverHardwareDTO.setAvailableMemory(globalMemory.getAvailable());
        serverHardwareDTO.setTotalMemory(globalMemory.getTotal());
        serverHardwareDTO.setSwapUsedMemory(globalMemory.getSwapUsed());
        serverHardwareDTO.setSwapTotalMemory(globalMemory.getSwapTotal());

        CentralProcessor processor = hal.getProcessor();

        long[] prevTicks = processor.getSystemCpuLoadTicks();

        // Wait a second...
        Util.sleep(1000);
        long[] ticks = processor.getSystemCpuLoadTicks();

        long user = ticks[TickType.USER.getIndex()] - prevTicks[TickType.USER.getIndex()];
        long nice = ticks[TickType.NICE.getIndex()] - prevTicks[TickType.NICE.getIndex()];
        long sys = ticks[TickType.SYSTEM.getIndex()] - prevTicks[TickType.SYSTEM.getIndex()];
        long idle = ticks[TickType.IDLE.getIndex()] - prevTicks[TickType.IDLE.getIndex()];
        long iowait = ticks[TickType.IOWAIT.getIndex()] - prevTicks[TickType.IOWAIT.getIndex()];
        long irq = ticks[TickType.IRQ.getIndex()] - prevTicks[TickType.IRQ.getIndex()];
        long softirq = ticks[TickType.SOFTIRQ.getIndex()] - prevTicks[TickType.SOFTIRQ.getIndex()];
        long steal = ticks[TickType.STEAL.getIndex()] - prevTicks[TickType.STEAL.getIndex()];
        long totalCpu = user + nice + sys + idle + iowait + irq + softirq + steal;
        serverHardwareDTO.setUseCpu(user);
        serverHardwareDTO.setNiceCpu(nice);
        serverHardwareDTO.setSysCpu(sys);
        serverHardwareDTO.setIdleCpu(idle);
        serverHardwareDTO.setIoWaitCpu(iowait);
        serverHardwareDTO.setIrqCpu(irq);
        serverHardwareDTO.setSoftirqCpu(softirq);
        serverHardwareDTO.setStealCpu(steal);
        serverHardwareDTO.setTotalCpu(totalCpu);

        try {
            HWDiskStore[] h = hal.getDiskStores();
            serverHardwareDTO.setDisks(h);
        } catch (Throwable error){
            error.printStackTrace();
        }
        return new ResponseEntity<>(serverHardwareDTO,HttpStatus.OK);
    }
}
