package com.dao.memory;

import com.dao.certificate.CertificateInfo;
import com.dao.certificate.entity.Verification;
import com.dao.common.log.RMSLogService;
import com.dao.common.version.AppVersionDTO;
import com.dao.config.LogAppenderWithHeader;
import com.dao.entity.vehicle.VehicleType;
import com.dao.init.RouteChangeDTO;
import com.dao.template.entity.Tab;
import com.dao.util.Util;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections.CollectionUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;
import java.io.BufferedReader;
import java.io.File;
import java.io.InputStreamReader;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import com.dao.util.NullSafeConcurrentMap;
import java.util.stream.Collectors;

/**
 * @author wangrifeng
 */

@Slf4j
@Service
public class CommonSiteMemoryManager {

    private static Map<Integer, CommonSiteMemory> pool = new NullSafeConcurrentMap<>();

    private RMSLogService rmsLogService;

    @Autowired
    private void initLog(RMSLogService rmsLogService) {
        rmsLogService.setLog(log);
        this.rmsLogService = rmsLogService;
    }

    /**
     * 添加Site 内存
     *
     * @param siteId
     */
    private synchronized void initSiteMemory(Integer siteId) {
        CommonSiteMemory siteMemory = pool.get(siteId);
        if (siteMemory == null) {
            siteMemory = new CommonSiteMemory(siteId);
            pool.put(siteId, siteMemory);
        }
    }

    public void removeSiteMemory(Integer siteId) {
        pool.remove(siteId);
    }

    /**
     * 获取site内存,没有就创建
     *
     * @param siteId
     * @return
     */
    public CommonSiteMemory getSiteMemory(Integer siteId) {
        CommonSiteMemory siteMemory = pool.get(siteId);
        if (siteMemory == null) {
            this.initSiteMemory(siteId);
            siteMemory = pool.get(siteId);
        }

        return siteMemory;
    }

    /**
     * 获取已有的site
     *
     * @return
     */
    public Set<Integer> getSiteIds() {
        return pool.keySet();
    }

    /**
     * 路由信息
     */
    private RouteChangeDTO mixVehicleRouteChangeDTO;

    /**
     * 系统锁
     */
    private boolean systemLock = false;

    /**
     * app版本
     */
    private Map<String, AppVersionDTO> versionMap = new NullSafeConcurrentMap<>();

    /**
     * 系统参数模版
     */
    private Map<String, List<Tab>> tabTemplateMap = new NullSafeConcurrentMap<>();

    /**
     * 翻译详情
     */
    private Map<String, Map<String, String>> translationDetail = new NullSafeConcurrentMap<>();

    /**
     * 默认翻译
     */
    private Map<String, Map<String, String>> defaultTranslation = new NullSafeConcurrentMap<>();


//	/**
//	 * 设备动作列表,可供，地图编程，自定义任务，build路径动作，定义使用
//	 */
//	private List<DeviceAction>  deviceActions = new ArrayList<>();

    public void setUsbDevice(Boolean flag) {
        GlobalMemory.hasUsbDevice = flag;
    }

    public Boolean getUsbDevice() {
        return GlobalMemory.hasUsbDevice;
    }

    /**
     * 获取授权验证信息
     *
     * @return
     */
    public Verification getVerification() {
        return GlobalMemory.verification;
    }

    /**
     * 保存授权信息
     *
     * @param verification
     */
    public void saveVerification(Verification verification) {
        GlobalMemory.verification = verification;
    }

    /**
     * 获取路由信息
     *
     * @return
     */
    public RouteChangeDTO getMixVehicleRouteChangeDTO() {
        return mixVehicleRouteChangeDTO;
    }

    /**
     * 获取路由信息
     *
     * @return
     */
    public void setMixVehicleRouteChangeDTO(RouteChangeDTO mixVehicleRouteChangeDTO) {
        this.mixVehicleRouteChangeDTO = mixVehicleRouteChangeDTO;
    }

    /**
     * 设置系统锁
     *
     * @param systemLock
     */
    public void setSystemLock(boolean systemLock) {
        this.systemLock = systemLock;
    }

    /**
     * 获取系统锁
     *
     * @return
     */
    public boolean isSystemLock() {
        return systemLock;
    }

    /**
     * 获取授权信息
     *
     * @return
     */
    public CertificateInfo getSystemInfoDTO() {
        return GlobalMemory.systemInfoDTO;
    }

    /**
     * 保存授权信息
     *
     * @param systemInfoDTO
     */
    public void saveSystemInfoDTO(CertificateInfo systemInfoDTO) {
        GlobalMemory.systemInfoDTO = systemInfoDTO;
    }

    /**
     * 移出授权信息
     */
    public void removeSystemInfoDTO() {
        GlobalMemory.systemInfoDTO = null;
    }

    /**
     * 初始版本信息
     *
     * @param appName
     * @param path
     */
    public void initAppVersion(String appName, String path) {
        if (versionMap.get(appName) == null) {
            AppVersionDTO appVersionDTO = null;
            try {
                if (path.contains("jar") && !appName.equals(Util.Dao)) {
                    int i = path.lastIndexOf(".");
                    path = path.substring(0, i);
                    i = path.lastIndexOf(File.separator) + 1;
                    path = path.substring(i);
                    i = path.indexOf("-") + 1;
                    path = path.substring(i);
                } else {
                    StringBuilder stringBuilder = new StringBuilder();
                    ClassPathResource classPathResource = new ClassPathResource("git.properties");
                    InputStreamReader inputStreamReader = new InputStreamReader(classPathResource.getInputStream(), "UTF-8");
                    BufferedReader bufferedReader = new BufferedReader(inputStreamReader);
                    List<String> version = bufferedReader.lines().filter(s -> s.contains("git.build.version")).collect(Collectors.toList());
                    if (!CollectionUtils.isEmpty(version)) {
                        path = version.get(0).split("=")[1];
                    }
//					String tmp = null;
//					while ((tmp = bufferedReader.readLine()) != null) {
//						stringBuilder.append(tmp);
//					}
                    rmsLogService.debug(null, "platForm版本号初始化路径[{}]", path);
//					path = path.replace("!", "");//打出的包路径包含感叹号
//					InputStream in = new FileInputStream(path+"/git.properties");
//					rmsLogService.debug(null, "platForm版本号初始化路径[{}]",path);
//					//InputStream in = this.getClass().getResourceAsStream("/git.properties");
//					InputStreamReader isr = new InputStreamReader(in);
//					BufferedReader reader = new BufferedReader(isr);
//					Properties props = new Properties();
//					props.load(reader);
//					reader.close();
//					path = props.getProperty("git.build.version");
                }
                appVersionDTO = new AppVersionDTO();
                appVersionDTO.setAppName(appName);
                appVersionDTO.setVersion(path);
                versionMap.put(appName, appVersionDTO);
                LogAppenderWithHeader.header.put(Util.Dao, path);
                //LogAppenderWithHeader.header.put(appName,path);
                //推给sso版本信息
                //ssoService.pushAppVersion(versionMap);
            } catch (Exception e) {
                appVersionDTO = new AppVersionDTO();
                appVersionDTO.setAppName(appName);
                appVersionDTO.setVersion("5.4.0-SNAPSHOT");
                versionMap.put(appName, appVersionDTO);
                //LogAppenderWithHeader.header.put(Util.Dao,path);
                rmsLogService.error(null, "platForm版本号初始化异常，原因[{}]", Util.getExceptionInfo(e));
            }
        }
    }

    /**
     * 获取版本信息
     *
     * @return
     */
    public Map<String, AppVersionDTO> getVersion() {
        return versionMap;
    }

    public void saveTemplateTab(String vehicleType, List<Tab> tabs) {
        tabTemplateMap.put(vehicleType, tabs);
    }

    /**
     * 获取背景系统参数
     *
     * @param vehicleType
     * @return
     */
    public List<Tab> getTemplateTab(String vehicleType) {
        return tabTemplateMap.get(vehicleType);
    }

    /**
     * 获取自定义的翻译模版
     *
     * @return
     */
    public Map<String, Map<String, String>> getTranslationDetail() {
        return translationDetail;
    }

    /**
     * 根据翻译语种获取翻译
     *
     * @param languageType
     * @return
     */
    public Map<String, String> getTranslationByLanguageType(String languageType) {
        return translationDetail.get(languageType);
    }

    /**
     * 保存默认翻译模版
     * @param translation
     */
//	public void saveTranslationDetail(Map<String,Map<String,String>> translation){
//		translationDetail = translation;
//	}

    /**
     * 保存默认翻译模版
     *
     * @param translation
     */
    public void saveTranslationDetail(Map<String, Map<String, String>> translation) {
        if (org.springframework.util.CollectionUtils.isEmpty(translation)) {
            return;
        }
        if (org.springframework.util.CollectionUtils.isEmpty(translationDetail)) {
            translationDetail = translation;
        } else {
            for (String languageType : translation.keySet()) {
                Map<String, String> translateMap = translationDetail.get(languageType);
                if (org.springframework.util.CollectionUtils.isEmpty(translateMap)) {
                    translationDetail.put(languageType, translation.get(languageType));
                } else {
                    translateMap.putAll(translation.get(languageType));
                }
            }
        }
    }

    /**
     * 获取默认的翻译模版
     *
     * @return
     */
    public Map<String, Map<String, String>> getDefaultTranslation() {
        return defaultTranslation;
    }

    /**
     * 保存默认翻译模版
     *
     */
//	public void saveDefaultTranslation(Map<String,Map<String,String>> translation){
//		defaultTranslation = translation;
//	}

    /**
     * 保存默认翻译模版
     *
     * @param translation
     */
    public void saveDefaultTranslation(Map<String, Map<String, String>> translation) {
        if (org.springframework.util.CollectionUtils.isEmpty(translation)) {
            return;
        }
        if (org.springframework.util.CollectionUtils.isEmpty(defaultTranslation)) {
            defaultTranslation = translation;
        } else {
            for (String languageType : translation.keySet()) {
                Map<String, String> translateMap = defaultTranslation.get(languageType);
                if (org.springframework.util.CollectionUtils.isEmpty(translateMap)) {
                    defaultTranslation.put(languageType, translation.get(languageType));
                } else {
                    translateMap.putAll(translation.get(languageType));
                }
            }
        }
    }

    public Map<String, VehicleType> getAllVehicleType(Integer siteId) {
        Map<String, VehicleType> vehicleTypeMap = new HashMap<>();
        CommonSiteMemory commonSiteMemory = getSiteMemory(siteId);
        for (VehicleType vehicleType : GlobalMemory.vehicleTypeMap.values()) {
            vehicleTypeMap.put(vehicleType.getCode(), vehicleType);
        }
        vehicleTypeMap.putAll(commonSiteMemory.getVehicleTypeMap());
        return vehicleTypeMap;
    }

}