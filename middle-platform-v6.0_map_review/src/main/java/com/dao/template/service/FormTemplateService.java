package com.dao.template.service;


import com.google.gson.reflect.TypeToken;
import com.dao.common.log.RMSLogService;
import com.dao.memory.CommonSiteMemory;
import com.dao.memory.CommonSiteMemoryManager;
import com.dao.template.entity.*;
import com.dao.template.repository.TemplateRepository;
import com.dao.translate.I18nService;
import com.dao.util.Util;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;
import org.springframework.util.DigestUtils;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.lang.reflect.Type;
import java.time.LocalDateTime;
import java.util.*;

/**
 * @author：wangrifeng
 * @date: 2020/4/27
 */
@Slf4j
@Service
public class FormTemplateService {

    @Autowired
    private TemplateRepository formTemplateRepository;

//    @Autowired
//    private RabbitTemplate rabbitTemplate;

    @Autowired
    private I18nService i18nService;

    @Autowired
    private CommonSiteMemoryManager commonSiteMemoryManager;



    public static final String TEMPLATE_FILE_NAME = "template.json";

    public static final String TOTE_TEMPLATE_FILE_NAME = "toteTemplate.json";

    public static final String Latent_TEMPLATE_FILE_NAME = "latentTemplate.json";

    public static final String Sorter_TEMPLATE_FILE_NAME = "sorterTemplate.json";

    public static final String Fork_TEMPLATE_FILE_NAME = "forkTemplate.json";


//    private static final List<Tab> tabTemplate = initTemplate(VehicleType.All,TEMPLATE_FILE_NAME);

    private static final String FORM_TEMPLATE_CACHED_MD5 = "FORM_TEMPLATE_CACHED_MD5";

    //private static Map<String,String> formTemplateCachedMD5 = new NullSafeConcurrentMap<>();
    /**
     * 存储时 的后缀
     */
//    private static final String LATENT_LIFTING = "_LatentLifting";

    private RMSLogService rmsLogService;

    @Autowired
    void initLog(RMSLogService rmsLogService) {
        rmsLogService.setLog(log);
        this.rmsLogService = rmsLogService;
    }

    public List<Tab> getTabs(String vehicleType){

        List<Tab> tabs = commonSiteMemoryManager.getTemplateTab(vehicleType);
        while (CollectionUtils.isEmpty(tabs)){
            switch (vehicleType){
                case "All":
                    tabs = initTemplate(vehicleType,TEMPLATE_FILE_NAME);
                    break;
                case "LatentLifting":
                    tabs = initTemplate(vehicleType,Latent_TEMPLATE_FILE_NAME);
                    break;
                case "Tote":
                    tabs = initTemplate(vehicleType,TOTE_TEMPLATE_FILE_NAME);
                    break;
                case "Sorter":
                    tabs = initTemplate(vehicleType,Sorter_TEMPLATE_FILE_NAME);
                    break;
                case "ForkLifting":
                    tabs = initTemplate(vehicleType,Fork_TEMPLATE_FILE_NAME);
                    break;
                default:
                    break;
            }
        }
        return tabs;
    }

    public FormTemplate saveFormTemplate(FormTemplate formTemplate) {

        if (null != formTemplate && formTemplate.getSiteId() != null && formTemplate.getVehicleType() != null) {
            List<Tab> tabTemplate = getTabs(formTemplate.getVehicleType());
            formTemplate.setTabs(tabTemplate);
            //formTemplate.setUpdatedByUser(UserThreadLocalManager.getUserName());
            formTemplate.setUpdateTime(LocalDateTime.now());
            formTemplate.setTemplateId(formTemplate.getSiteId()+"_"+formTemplate.getVehicleType());
            FormTemplate templateReturn = formTemplateRepository.save(formTemplate);
            //通知其他项目加载
            if (templateReturn != null) {
                notifyFormTemplateRefreshed(templateReturn.getSiteId(),formTemplate.getVehicleType());
            }
            return templateReturn;
        }
        return formTemplate;
    }

    public void updateTemplate(Integer siteId, Map<String, Object> keyValue,String vehicleType) {
        FormTemplate formTemplate = getCachedFormTemplateBySiteIdAndTemplateId(siteId,vehicleType);
        Map<String, Object> oldKeyValue = formTemplate.getKeyValue();
        if (oldKeyValue == null) {
            oldKeyValue = new HashMap<>();
        }
        List<Tab> tabs = getTabs(formTemplate.getVehicleType());
        if(tabs != null){
            String clone = Util.GSON.toJson(tabs);
            Type type = new TypeToken<List<Tab>>() {
            }.getType();
            List<Tab> cloneTabs = Util.GSON.fromJson(clone, type);
            if (oldKeyValue == null) {
                oldKeyValue = new HashMap<>();
            }
            for (Tab tab : cloneTabs) {
                List<TabContent> tabContents = tab.getTabContent();
                for (TabContent tabContent : tabContents) {
                    List<Group> groups = tabContent.getGroup();
                    for (Group group : groups) {
                        String key = group.getKey();
                        if (keyValue.get(key) != null) {
                            group.setDefaultValue(keyValue.get(key));
                            oldKeyValue.put(key, keyValue.get(key));
                        } else if (oldKeyValue.get(key) != null) {
                            group.setDefaultValue(oldKeyValue.get(key));
                        }

                    }
                }
            }
            formTemplate.setKeyValue(oldKeyValue);
            formTemplate.setUiTabs(tabs);
            saveFormTemplate(formTemplate);
        }

        /**
         * 检查是否有设置时区id
         */
        this.updateClientTimezone(siteId,keyValue);
    }

    public FormTemplate exchangeTemplate(FormTemplate formTemplate) {
        Map<String, Object> oldKeyValue = formTemplate.getKeyValue();
        List<Tab> tabs = getTabs(formTemplate.getVehicleType());
        if(tabs != null){
            String clone = Util.GSON.toJson(tabs);
            Type type = new TypeToken<List<Tab>>() {
            }.getType();
            List<Tab> cloneTabs = Util.GSON.fromJson(clone, type);
            if (oldKeyValue == null) {
                oldKeyValue = new HashMap<>();
            }
            for (Tab tab : cloneTabs) {
                List<TabContent> tabContents = tab.getTabContent();
                if(!CollectionUtils.isEmpty(tabContents)){
                    for (TabContent tabContent : tabContents) {
                        List<Group> groups = tabContent.getGroup();
                        if(!CollectionUtils.isEmpty(groups)){
                            for (Group group : groups) {
                                String key = group.getKey();
                                if (oldKeyValue.get(key) != null) {
                                    group.setDefaultValue(oldKeyValue.get(key));
                                } else {
                                    oldKeyValue.put(group.getKey(), group.getDefaultValue());
                                }

                            }
                        }
                    }
                }

            }
            formTemplate.setKeyValue(oldKeyValue);
            formTemplate.setUiTabs(cloneTabs);
            formTemplate.setTabs(cloneTabs);
        }
        return formTemplate;
    }

    /**
     * 根据key获取参数对应的值
     *
     * @param siteId
     * @param key
     * @param <T>
     * @return
     */
    public <T> T getParamValue(Integer siteId,String vehicleType, String key) {
        T value = null;
        FormTemplate formTemplate = getCachedFormTemplateBySiteIdAndTemplateId(siteId,"All");
        try {
            value = (T) formTemplate.getKeyValue().get(key);
        } catch (Exception e) {
            value = null;
        }

        return value;
    }

    /**
     * 根据key获取参数对应的值,无则返回默认值
     *
     * @param siteId
     * @param key
     * @param defaultValue
     * @param <T>
     * @return
     */
    public <T> T getParamValue(Integer siteId,String vehicleType,String key, Object defaultValue) {
        T value = null;
        FormTemplate formTemplate = getCachedFormTemplateBySiteIdAndTemplateId(siteId,"All");
        try {
            if(formTemplate == null){
                return (T) defaultValue;
            }
            Object originalValue = formTemplate.getKeyValue().get(key);
            if (originalValue == null) {
                return (T) defaultValue;
            }
            if (defaultValue instanceof Integer) {
                if (originalValue instanceof Double) {
                    value = (T) new Integer(((Double) originalValue).intValue());
                } else if (originalValue instanceof Integer) {
                    value = (T) originalValue;
                }
            } else if (defaultValue instanceof Double) {
                if (originalValue instanceof Integer) {
                    value = (T) new Double(((Integer) originalValue).doubleValue());
                } else if (originalValue instanceof Double) {
                    value = (T) originalValue;
                }
            } else {
                value = (T) originalValue;
            }

        } catch (Exception e) {
            rmsLogService.warn(siteId,"siteId:[{}],key:[{}]数据类型转换出错,message:[{}]", siteId, key, e.getMessage());
            value = (T) defaultValue;
        }

        return value;
    }


    public void notifyFormTemplateRefreshed(int siteId,String vehicleType) {
        updateFormTemplateCachedTimestamp(siteId, null,vehicleType);
        FormTemplate formTemplate = getCachedFormTemplateBySiteIdAndTemplateId(siteId,vehicleType);


//        rabbitTemplate.convertAndSend("amq.topic", TemplateConstant.TEMPLATE_UI_SEND, Util.GSON.toJson(formTemplate));

    }

    public void updateTemplate(String message) {
        FormTemplate formTemplate = Util.GSON.fromJson(message, FormTemplate.class);
        String vehicleType = formTemplate.getVehicleType();
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(formTemplate.getSiteId());
        CachedFormTemplate cachedFormTemplate = commonSiteMemory.getCachedFormTemplate(vehicleType);
        if (cachedFormTemplate != null) {
            if (cachedFormTemplate.getFormTemplate().getUpdateTime().isBefore(formTemplate.getUpdateTime())) {
                String md5 = getFormTemplateCachedMd5(formTemplate.getSiteId(),vehicleType);
                cachedFormTemplate = new CachedFormTemplate(formTemplate, md5);
                commonSiteMemory.saveCachedFormTemplate(cachedFormTemplate);
            }
        }
    }

    public FormTemplate getCachedFormTemplateBySiteIdAndTemplateId(Integer siteId, String vehicleType) {
        if (siteId == null) {
            return null;
        }
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        CachedFormTemplate cachedFormTemplate = commonSiteMemory.getCachedFormTemplate(vehicleType);

        boolean needToReload = false;
        if (cachedFormTemplate == null) {
            needToReload = true;
        } else {
            String preMD5 = getFormTemplateCachedMd5(siteId,vehicleType);
            if (cachedFormTemplate.getMd5() == null || !cachedFormTemplate.getMd5().equals(preMD5)) {
                needToReload = true;
            }
            FormTemplate formTemplate = cachedFormTemplate.getFormTemplate();
            if(CollectionUtils.isEmpty(formTemplate.getUiTabs())|| CollectionUtils.isEmpty(formTemplate.getTabs())){
                needToReload = true;
            }
        }

        if (needToReload) {
            Optional<FormTemplate> template = formTemplateRepository.findById(siteId+"_"+vehicleType);
            FormTemplate formTemplate = null;
            if (template.isPresent()) {
                rmsLogService.debug(siteId,"获取[{}]系统参数!",vehicleType);
                formTemplate = template.get();
                formTemplate.setVehicleType(vehicleType);
                formTemplate = exchangeTemplate(formTemplate);
                CachedFormTemplate cachedTemplate = new CachedFormTemplate(formTemplate, DigestUtils.md5DigestAsHex(Util.GSON.toJson(formTemplate).getBytes()));
                updateFormTemplateCachedTimestamp(siteId, cachedTemplate.getMd5(),vehicleType);
                commonSiteMemory.saveCachedFormTemplate(cachedTemplate);
                return formTemplate;
            } else {
                rmsLogService.debug(siteId,"新建[{}]系统参数!",vehicleType);
                formTemplate = new FormTemplate();
                formTemplate.setVehicleType(vehicleType);
//                formTemplate.setSystem(systemKey);
                List<Tab> tabTemplate = getTabs(vehicleType);
                String clone = Util.GSON.toJson(tabTemplate);
                Type type = new TypeToken<List<Tab>>() {
                }.getType();
                List<Tab> tabs = Util.GSON.fromJson(clone, type);
                formTemplate.setTabs(tabs);
                formTemplate.setUiTabs(tabs);
                formTemplate.setSiteId(siteId);
                formTemplate = exchangeTemplate(formTemplate);
                return saveFormTemplate(formTemplate);
            }
        }
        return cachedFormTemplate.getFormTemplate();
    }

    /**
     * 初始化系统参数
     * @param vehicleType
     * @param fileName
     * @return
     */
    public List<Tab> initTemplate(String vehicleType,String fileName) {
        StringBuilder stringBuilder = new StringBuilder();
        try {
            ClassPathResource classPathResource = new ClassPathResource(fileName);
            InputStreamReader inputStreamReader = new InputStreamReader(classPathResource.getInputStream(), "UTF-8");
            BufferedReader bufferedReader = new BufferedReader(inputStreamReader);
            String tmp = null;
            while ((tmp = bufferedReader.readLine()) != null) {
                stringBuilder.append(tmp);
            }
            bufferedReader.close();
            Type type = new TypeToken<List<Tab>>() {
            }.getType();
            List<Tab> tabs = Util.GSON.fromJson(stringBuilder.toString(), type);
            if (null != commonSiteMemoryManager.getTemplateTab(vehicleType)) {
                commonSiteMemoryManager.getTemplateTab(vehicleType).addAll(tabs);
            } else {
                commonSiteMemoryManager.saveTemplateTab(vehicleType,tabs);
            }
            rmsLogService.info(null,"场景:{},文件名:{},系统参数template初始化",vehicleType,fileName);
            return tabs;
        } catch (Exception e) {
            rmsLogService.error(null,"场景:{},文件名:{},系统参数template初始化时发生异常:{}",vehicleType,fileName,e.getMessage());
        }
        return null;
    }

    /**
     * 初始化系统参数
     * @param vehicleType
     * @param inputStream
     * @param fileName
     * @return
     */
    public List<Tab> initTemplate(String vehicleType, InputStream inputStream, String fileName) {
        StringBuilder stringBuilder = new StringBuilder();
        try {
            InputStreamReader inputStreamReader = new InputStreamReader(inputStream, "UTF-8");
            BufferedReader bufferedReader = new BufferedReader(inputStreamReader);
            String tmp = null;
            while ((tmp = bufferedReader.readLine()) != null) {
                stringBuilder.append(tmp);
            }
            bufferedReader.close();
            Type type = new TypeToken<List<Tab>>() {
            }.getType();
            List<Tab> tabs = Util.GSON.fromJson(stringBuilder.toString(), type);
            if (null != commonSiteMemoryManager.getTemplateTab(vehicleType)) {
                commonSiteMemoryManager.getTemplateTab(vehicleType).addAll(tabs);
            } else {
                commonSiteMemoryManager.saveTemplateTab(vehicleType,tabs);
            }
            rmsLogService.info(null,"场景:{},文件名:{},系统参数template初始化",vehicleType,fileName);
            return tabs;
        } catch (Exception e) {
            rmsLogService.error(null,"场景:{},文件名:{},系统参数template初始化时发生异常:{}",vehicleType,fileName,e.getMessage());
        }
        return null;
    }

    private void updateFormTemplateCachedTimestamp(Integer siteId, String md5, String vehicleType) {
        if (md5 == null) {
            md5 = "";
        }
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        commonSiteMemory.saveFormTemplateMD5(vehicleType,md5);
    }

    private String getFormTemplateCachedMd5(Integer siteId, String vehicleType) {
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        return commonSiteMemory.getFormTemplateMD5(vehicleType);
    }

    /**
     * 获取翻译过的参数模板
     *
     * @param siteId
     * @return
     */
    public FormTemplate getFormTemplateByI18N(Integer siteId,String vehicleType, String language) {
        FormTemplate formTemplates = this.getCachedFormTemplateBySiteIdAndTemplateId(siteId,vehicleType);
        //深度复制一个对象
        String mapString = Util.GSON.toJson(formTemplates);
        FormTemplate formTemplate = Util.GSON.fromJson(mapString, FormTemplate.class);
        List<Tab> tab = getTabs(vehicleType);
        String tabString = Util.GSON.toJson(tab);
        Type type = new TypeToken<List<Tab>>() {
        }.getType();
        List<Tab> uiTabs = Util.GSON.fromJson(tabString, type);
        List<String> keys = new ArrayList<>();
        List<TabContent> tabContentList;
        List<Group> groupList;
        Map<String,Object> oldKeyValue = formTemplate.getKeyValue();
        for (Tab uiTab : uiTabs) {
            keys.add(uiTab.getName());
            tabContentList = uiTab.getTabContent();
            for (TabContent tabContent : tabContentList) {
                keys.add(tabContent.getGroupName());
                groupList = tabContent.getGroup();
                for (Group group : groupList) {
                    keys.add(group.getName());
                    keys.add(group.getDescription());

                    if (!CollectionUtils.isEmpty(group.getItems())){
                        for (Item item : group.getItems()) {
                            keys.add(item.getLabel());
                        }
                    }
                    if (oldKeyValue != null && oldKeyValue.get(group.getKey()) != null) {
                        group.setDefaultValue(oldKeyValue.get(group.getKey()));
                    }
                }
            }
        }
        Map<String, String> valueMaps = i18nService.batchGetValueFromI18N(keys, language);

        for (Tab uiTab : uiTabs) {
            keys.add(uiTab.getName());
            uiTab.setName(valueMaps.get(uiTab.getName()));
            tabContentList = uiTab.getTabContent();
            for (TabContent tabContent : tabContentList) {
                keys.add(tabContent.getGroupName());
                tabContent.setGroupName(valueMaps.get(tabContent.getGroupName()));
                groupList = tabContent.getGroup();
                for (Group group : groupList) {
                    group.setName(valueMaps.get(group.getName()));
                    group.setDescription(valueMaps.get(group.getDescription()));

                    if (!CollectionUtils.isEmpty(group.getItems())){
                        for (Item item : group.getItems()) {
                            item.setLabel(valueMaps.get(item.getLabel()));
                        }
                    }
                }
            }
        }
        //formTemplate.setTabs(uiTabs);
        formTemplate.setUiTabs(uiTabs);
        return formTemplate;
    }

    /**
     * 更新时区
     * @param siteId
     * @param keyValue
     */
    private void updateClientTimezone(Integer siteId, Map<String, Object> keyValue){
        if (CollectionUtils.isEmpty(keyValue)){
            return;
        }
        if (keyValue.containsKey(TemplateConstant.CLIENT_TIMEZONE_ID)){
            Object timezoneIdObj =  keyValue.get(TemplateConstant.CLIENT_TIMEZONE_ID);
            if (timezoneIdObj!=null){
                CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
                commonSiteMemory.setTimeZoneId( (String) timezoneIdObj);
            }
        }
    }

    public void deleteTemplateBySiteId(Integer siteId){
        formTemplateRepository.deleteBySiteId(siteId);
    }

}
