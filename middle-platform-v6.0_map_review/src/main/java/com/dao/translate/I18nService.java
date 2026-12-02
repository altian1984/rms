package com.dao.translate;

import com.dao.certificate.dto.LimitValidationDTO;
import com.dao.certificate.service.SystemInfoService;
import com.google.gson.reflect.TypeToken;
import com.dao.common.ResultCode;
import com.dao.common.SpringDataPageable;
import com.dao.common.dto.PageResponseDTO;
import com.dao.common.exception.RMSException;
import com.dao.common.log.RMSLogService;
import com.dao.interceptor.UserThreadLocalManager;
import com.dao.memory.CommonSiteMemoryManager;
import com.dao.translate.dto.*;
import com.dao.translate.entity.LanguageModel;
import com.dao.translate.entity.LanguageType;
import com.dao.translate.entity.Translation;
import com.dao.util.Constant;
import com.dao.util.JsonUtils;
import com.dao.util.Util;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.helpers.FormattingTuple;
import org.slf4j.helpers.MessageFormatter;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.PathResource;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.time.LocalDateTime;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * @author wangrifeng
 * @description:
 * @date 2020/03/03
 */

@Service
@Slf4j
public class I18nService {



    private final static String APP_CODE = "BE";

    private static String defaultLanguageType = "zh-CN";

    @Autowired
    private TranslationRepository translationRepository;

    @Autowired
    private LanguageTypeRepository languageTypeRepository;

    @Autowired
    private MongoTemplate mongoTemplate;

    @Autowired
    private CommonSiteMemoryManager commonSiteMemoryManager;

    @Autowired
    private SystemInfoService systemInfoService;

    private RMSLogService rmsLogService;

    @Autowired
    void initLog(RMSLogService rmsLogService) {
        rmsLogService.setLog(log);
        this.rmsLogService = rmsLogService;
    }

    /**
     * 增加或修改
     *
     * @param translation
     */
    public void addOrUpdateTranslation(Translation translation) {
        try {
            if(translation.getLanguageMap() != null){
                for(String key : translation.getLanguageMap().keySet()){
                    LimitValidationDTO limitValidationDTO = systemInfoService.checkLanguage(key);
                    if(limitValidationDTO != null && !limitValidationDTO.isValid()){
                        throw new RMSException(ResultCode.FAILED.getCode(), limitValidationDTO.getMessage());
                    }
                }
            }
        }catch (Exception e){
            throw new RMSException(ResultCode.FAILED.getCode(), "验证异常:{}", Util.getExceptionInfo(e));
        }
        if (org.apache.commons.lang3.StringUtils.isEmpty(translation.getId())) {
            this.addTranslation(translation);
        } else {
            this.updateTranslation(translation);
        }
    }

    /**
     * 增加
     *
     * @param translation
     */
    private void addTranslation(Translation translation) {
        if (org.apache.commons.lang3.StringUtils.isEmpty(translation.getAppCode())) {
            throw new RMSException(ResultCode.FAILED.getCode(), "AppCode is empty");
        }
        if (org.apache.commons.lang3.StringUtils.isEmpty(translation.getLanguageKey())) {
            throw new RMSException(ResultCode.FAILED.getCode(), "LanguageKey is empty");
        }
        try {
            if(translation.getLanguageMap() != null){
                for(String key : translation.getLanguageMap().keySet()){
                    LimitValidationDTO limitValidationDTO = systemInfoService.checkLanguage(key);
                    if(limitValidationDTO != null && !limitValidationDTO.isValid()){
                        throw new RMSException(ResultCode.FAILED.getCode(), limitValidationDTO.getMessage());
                    }
                }
            }
        }catch (Exception e){
            throw new RMSException(ResultCode.FAILED.getCode(), "验证异常:{}", Util.getExceptionInfo(e));
        }
        Translation existTranslation = translationRepository.getByAppCodeAndLanguageKey(translation.getAppCode(), translation.getLanguageKey());
        if (existTranslation != null) {
            throw new RMSException(ResultCode.FAILED.getCode(), translation.getAppCode() + ",is exist key:" + translation.getLanguageKey());
        }
        if (CollectionUtils.isEmpty(translation.getLanguageMap())) {
            throw new RMSException(ResultCode.FAILED.getCode(), "languageMap is empty");
        }
        translation.createId(translation.getAppCode(),translation.getLanguageKey());
        translationRepository.save(translation);
        translationInIt();
    }

    /**
     * 修改
     *
     * @param newTranslation
     */
    private void updateTranslation(Translation newTranslation) {
        try {
            if(newTranslation.getLanguageMap() != null){
                for(String key : newTranslation.getLanguageMap().keySet()){
                    LimitValidationDTO limitValidationDTO = systemInfoService.checkLanguage(key);
                    if(limitValidationDTO != null && !limitValidationDTO.isValid()){
                        throw new RMSException(ResultCode.FAILED.getCode(), limitValidationDTO.getMessage());
                    }
                }
            }
        }catch (Exception e){
            throw new RMSException(ResultCode.FAILED.getCode(), "验证异常:{}", Util.getExceptionInfo(e));
        }
        Translation oldTranslation = translationRepository.getById(newTranslation.getId());
        if (oldTranslation == null) {
            throw new RMSException(ResultCode.FAILED.getCode(), "Not find id:" + newTranslation.getId());
        }
        String appCode = newTranslation.getAppCode();
        String languageKey = newTranslation.getLanguageKey();

        if (org.apache.commons.lang3.StringUtils.isNotEmpty(appCode)) {
            oldTranslation.setAppCode(appCode);
        }
        if (org.apache.commons.lang3.StringUtils.isNotEmpty(languageKey)) {
            oldTranslation.setLanguageKey(languageKey);
        }
        Translation existTranslation = translationRepository.getByAppCodeAndLanguageKey(appCode, languageKey);
        if (existTranslation != null && (!existTranslation.getId().equals(newTranslation.getId()))) {
            throw new RMSException(ResultCode.FAILED.getCode(), appCode + "is exist key:" + languageKey);
        }
        if (org.apache.commons.lang3.StringUtils.isNotEmpty(newTranslation.getRemake())) {
            oldTranslation.setRemake(newTranslation.getRemake());
        }
        if (!CollectionUtils.isEmpty(newTranslation.getLanguageMap())) {
            oldTranslation.setLanguageMap(newTranslation.getLanguageMap());
        }
        if (newTranslation.getVersion() != null) {
            oldTranslation.setVersion(newTranslation.getVersion());
        }
        oldTranslation.setUpdateTime(LocalDateTime.now());
        //oldTranslation.setUpdatedByUser(UserThreadLocalManager.getUserName());
        oldTranslation.createId(appCode,languageKey);
        translationRepository.save(oldTranslation);
        translationInIt();
    }

    /**
     * 批量更新
     *
     * @param translations
     */
    public void batchUpdateTranslation(List<Translation> translations) {
        if (CollectionUtils.isEmpty(translations)) {
            throw new RMSException(ResultCode.FAILED.getCode(), "Param is empty");
        }
        for (Translation translation : translations) {
            boolean flag = true;
            try {
                if(translation.getLanguageMap() != null){
                    for(String key : translation.getLanguageMap().keySet()){
                        LimitValidationDTO limitValidationDTO = systemInfoService.checkLanguage(key);
                        if(limitValidationDTO != null && !limitValidationDTO.isValid()){
                            rmsLogService.error(null,"更新翻译[{}]失败:{}",translation.getLanguageKey(),limitValidationDTO.getMessage());
                            flag = false;
                        }
                    }
                }
            }catch (Exception e){
                rmsLogService.error(null,"更新翻译[{}]失败:{}",translation.getLanguageKey(),e.getMessage());
                flag = false;
            }
            if(flag){
                this.updateTranslation(translation);
            }
        }
        translationInIt();
    }

    public void importTranslation(BatchImportTranslationDTO batchImportTranslationDTO){
        String appCode = batchImportTranslationDTO.getAppCode();
        if (appCode == null) {
            throw new RMSException(ResultCode.FAILED.getCode(), "appCode is empty");
        }
        if(!batchImportTranslationDTO.getMerge()){
            this.deleteByAppCode(appCode);
        }
        Map<String,Map<String,String>> translationDetail = batchImportTranslationDTO.getTranslationDetail();
        List<String> keys = new ArrayList<>();
        if(!CollectionUtils.isEmpty(translationDetail)){
            keys = new ArrayList<>(translationDetail.keySet());
        }
        Map<String,Translation> oldTranslation = new HashMap<>();
        if(!CollectionUtils.isEmpty(keys)){
            oldTranslation = translationRepository.getByAppCodeAndLanguageKeyIn(appCode,keys).stream().collect(Collectors.toMap(Translation::getLanguageKey,
                    Function.identity(),(value1, value2)->value2));
        }
        List<Translation> standardTranslation = new ArrayList<>();
        for(String key : keys){
            Map<String,String> languageMap = translationDetail.get(key);
            Translation translation = oldTranslation.get(key);
            if(translation == null){
                translation = new Translation();
            }
            Map<String,String> oldLanguageMap = translation.getLanguageMap();
            if(oldLanguageMap == null){
                oldLanguageMap = new HashMap<>();
            }
            for(Map.Entry<String,String> typeEntry : languageMap.entrySet()){
                oldLanguageMap.put(typeEntry.getKey(),typeEntry.getValue());
            }
            translation.setLanguageKey(key);
            translation.setAppCode(appCode);
            translation.setLanguageMap(oldLanguageMap);
            translation.createId(appCode,key);
            standardTranslation.add(translation);
        }
        translationRepository.saveAll(standardTranslation);
        translationInIt();
    }

    /**
     * 批量导入
     */
    public void batchImportTranslation(BatchImportTranslationDTO batchImportTranslationDTO) {
        String appCode = batchImportTranslationDTO.getAppCode();
        if (appCode == null) {
            throw new RMSException(ResultCode.FAILED.getCode(), "appCode is empty");
        }
        this.deleteByAppCode(appCode);
        Map<String, Map<String, String>> translationDetail = batchImportTranslationDTO.getTranslationDetail();

        Map<String, Translation> translationMap = new HashMap<>();
        Map<String, String> languageKeyMap;
        Set<String> keySet;
        Translation translation;
        Map<String, String> languageMap;

        Set<String> languageTypes = translationDetail.keySet();
        for (String languageType : languageTypes) {
            try {
                LimitValidationDTO limitValidationDTO = systemInfoService.checkLanguage(languageType);
                if(limitValidationDTO != null && !limitValidationDTO.isValid()){
                    rmsLogService.error(null,"导入翻译失败:{}",limitValidationDTO.getMessage());
                    continue;
                }
            }catch (Exception e){
                rmsLogService.error(null,"导入翻译失败:{}",e.getMessage());
                continue;
            }
            languageKeyMap = translationDetail.get(languageType);
            keySet = languageKeyMap.keySet();
            for (String languageKey : keySet) {
                translation = translationMap.get(languageKey);
                if (translation == null) {
                    languageMap = new HashMap<>();
                    languageMap.put(languageType, languageKeyMap.get(languageKey));
                    translation = new Translation(appCode, languageKey, languageMap);
                } else {
                    languageMap = translation.getLanguageMap();
                    languageMap.put(languageType, languageKeyMap.get(languageKey));
                    translation.setUpdateTime(LocalDateTime.now());
                    //translation.setUpdatedByUser(UserThreadLocalManager.getUserName());
                }
                translationMap.put(languageKey, translation);
            }
        }

        translationRepository.saveAll(translationMap.values());
        translationInIt();
    }

    /**
     * 批量合并导入
     */
    public void batchMergeImportTranslation(BatchImportTranslationDTO batchImportTranslationDTO) {
        String appCode = batchImportTranslationDTO.getAppCode();
        if (appCode == null) {
            throw new RMSException(ResultCode.FAILED.getCode(), "appCode is empty");
        }

        Map<String, Map<String, String>> translationDetail = batchImportTranslationDTO.getTranslationDetail();

        Map<String, Translation> translationMap = new HashMap<>();
        List<Translation> translationList = translationRepository.getAllByAppCode(appCode);
        if (!CollectionUtils.isEmpty(translationList)) {
            translationList.stream().forEach(item -> translationMap.put(item.getLanguageKey(), item));
        }
        Map<String, String> languageKeyMap;
        Set<String> keySet;
        Translation translation;
        Map<String, String> languageMap;
        String languageValue = null;

        Set<String> languageTypes = translationDetail.keySet();
        for (String languageType : languageTypes) {
            try {
                LimitValidationDTO limitValidationDTO = systemInfoService.checkLanguage(languageType);
                if(limitValidationDTO != null && !limitValidationDTO.isValid()){
                    rmsLogService.error(null,"导入翻译失败:{}",limitValidationDTO.getMessage());
                    continue;
                }
            }catch (Exception e){
                rmsLogService.error(null,"导入翻译失败:{}",e.getMessage());
                continue;
            }
            languageKeyMap = translationDetail.get(languageType);
            keySet = languageKeyMap.keySet();
            for (String languageKey : keySet) {
                translation = translationMap.get(languageKey);
                if (translation == null) {
                    languageMap = new HashMap<>();
                    languageMap.put(languageType, languageKeyMap.get(languageKey));
                    //languageMap.putAll(languageKeyMap);
                    translation = new Translation(appCode, languageKey, languageMap);
                } else {
                    languageValue = languageKeyMap.get(languageKey);
                    if (org.apache.commons.lang3.StringUtils.isNotEmpty(languageValue)) {
                        languageMap = translation.getLanguageMap();
                        languageMap.put(languageType, languageValue);
                        //languageMap.putAll(languageKeyMap);
                        //translation.setUpdatedByUser(UserThreadLocalManager.getUserName());
                        translation.setUpdateTime(LocalDateTime.now());
                    }
                }
                translationMap.put(languageKey, translation);
            }
        }

        translationRepository.saveAll(translationMap.values());
        translationInIt();
    }

    /**
     * 根据id进行删除
     *
     * @param id
     */
    public void deleteById(String id) {
        translationRepository.deleteById(id);
        translationInIt();
    }

    /**
     * 根据id批量删除
     *
     * @param ids
     */
    public void batchDeleteById(List<String> ids) {
        if (!CollectionUtils.isEmpty(ids)) {
            for (String id : ids) {
                translationRepository.deleteById(id);
            }
        }
        translationInIt();
    }

    /**
     * 根据appCode进行删除
     *
     * @param appCode
     */
    public void deleteByAppCode(String appCode) {
        translationRepository.deleteAllByAppCode(appCode);
        translationInIt();
    }

    /**
     * 根据appCode和LanguageKey进行删除
     *
     * @param appCode
     * @param languageKey
     */
    public void deleteByAppCodeAndKey(String appCode, String languageKey) {
        translationRepository.deleteByAppCodeAndLanguageKey(appCode, languageKey);
        translationInIt();
    }

    /**
     * 查询全部
     *
     * @return
     */
    public List<Translation> getAllTranslation() {
        return translationRepository.findAll();
    }

    /**
     * 根据id查询
     *
     * @param id
     * @return
     */
    public Translation getById(String id) {
        return translationRepository.getById(id);
    }

    /**
     * 根据appCode和LanguageKey和语言种类进行查询值
     *
     * @param appCode
     * @param languageKey
     */
    public KeyAndValueDTO getValueByAppCodeAndKeyAndLanguageType(String appCode, String languageKey, String languageType) {
        Translation translation = translationRepository.getByAppCodeAndLanguageKey(appCode, languageKey);
        if (translation == null) {
            return null;
        }
        Map<String, String> languageMap = translation.getLanguageMap();
        if (CollectionUtils.isEmpty(languageMap)) {
            return null;
        }
        String value = languageMap.get(languageType);
        if (value == null) {
            return null;
        }
        return new KeyAndValueDTO(languageKey, value);
    }

    /**
     * 根据appCode查询全部翻译
     *
     * @param appCode
     * @return
     */
    public Map<String, Map<String, String>> getTranslationByAppCode(String appCode) {
        List<Translation> translationList = translationRepository.getAllByAppCode(appCode);
        //此map为Map<语言种类,Map<key,value>>
        Map<String, Map<String, String>> translationMap = new HashMap<>();
        if (!CollectionUtils.isEmpty(translationList)) {
            Map<String, String> map;
            String languageKey;
            String languageType;
            String languageValue;
            Map<String, String> detailMap;
            Set<Map.Entry<String, String>> entrySet;
            for (Translation translation : translationList) {
                map = translation.getLanguageMap();
                languageKey = translation.getLanguageKey();
                if (!CollectionUtils.isEmpty(map)) {
                    entrySet = map.entrySet();
                    for (Map.Entry<String, String> valueDetail : entrySet) {
                        languageType = valueDetail.getKey();
                        languageValue = valueDetail.getValue();
                        detailMap = translationMap.get(languageType);
                        if (null == detailMap) {
                            detailMap = new HashMap<>();
                            translationMap.put(languageType, detailMap);
                        }
                        detailMap.put(languageKey, languageValue);
                    }
                }
            }
        }
        return translationMap;
    }



    /**
     * 根据appCode查询全部翻译
     *
     * @param appCode
     * @return
     */
    public Map<String,List<Translation>> getTranslationsByAppCode(String appCode) {
        List<Translation> translationList = translationRepository.getAllByAppCode(appCode);
        //此map为Map<语言种类,Map<key,value>>
        Map<String, List<Translation>> translationMap = new HashMap<>();
        translationMap.put(LanguageModel.Custom.toString(),translationList);
        List<Translation> standardTranslation = new ArrayList<>();
        //后端翻译
        Map<String,Map<String,String>> defaultTranslation = commonSiteMemoryManager.getDefaultTranslation();
        if(appCode.equals("BE")){
            for(Map.Entry<String,Map<String,String>> keySet:defaultTranslation.entrySet()){
                Translation translation = new Translation();
                translation.setLanguageKey(keySet.getKey());
                translation.setLanguageMap(keySet.getValue());
                standardTranslation.add(translation);
            }
        }
        translationMap.put(LanguageModel.Standard.toString(),standardTranslation);
        return translationMap;
    }


    /**
     * 根据appCode和LanguageKey和语言种类进行查询值
     *
     * @param appCode
     * @param languageKeys
     */
    public Map<String, String> getBatchValueByAppCodeAndKeyAndLanguageType(String appCode, List<String> languageKeys, String languageType) {
        List<Translation> translations = translationRepository.getByAppCodeAndLanguageKeyIn(appCode, languageKeys);
        if (CollectionUtils.isEmpty(translations)) {
            return null;
        }
        Map valueMap = new HashMap();
        Map<String, String> languageMap;
        String value;
        for (Translation translation : translations) {
            languageMap = translation.getLanguageMap();
            if (!CollectionUtils.isEmpty(languageMap)) {
                value = languageMap.get(languageType);
                if (value == null) {
                    valueMap.put(translation.getLanguageKey(), translation.getLanguageKey());
                } else {
                    valueMap.put(translation.getLanguageKey(), languageMap.get(languageType));
                }
            }
        }

        return valueMap;
    }

    /**
     * 根据参数动态查询
     *
     * @param translationParamDTO
     * @return
     */
    public List<TranslationDTO> getTranslationByParam(TranslationParamDTO translationParamDTO) {
        Query query = translationParamDTO.buildQuery();
        List<String> languageTypes = translationParamDTO.getLanguageType();

        List<Translation> translationList = mongoTemplate.find(query, Translation.class);
        if (CollectionUtils.isEmpty(translationList)) {
            return new ArrayList<>();
        }
        List<TranslationDTO> translationDTOList = translationList.stream().map(item -> TranslationDTO.buildTranslationDTO(item, languageTypes)).collect(Collectors.toList());
        return translationDTOList;
    }

    /**
     * 动态分页查询
     *
     * @return
     */
    public PageResponseDTO getTranslationByPage(TransaltionPageParamDTO param) {

        Query query = param.buildQuery();
        SpringDataPageable pageable = new SpringDataPageable();
        //开始页
        pageable.setPageNumber(param.getCurrent());
        if (!param.pageSizeCheck()) {
            throw new RMSException(ResultCode.FAILED.getCode(), "Page param error，Please adjust pageSize");
        }
        //每页条数
        pageable.setPageSize(param.getSize());

        //查询出一共的条数
        Long total = mongoTemplate.count(query, Translation.class);
        Integer totalPage;
        if (total % param.getSize() == 0) {
            totalPage = total.intValue() / param.getSize();
        } else {
            totalPage = total.intValue() / param.getSize() + 1;
        }
        //查询
        pageable.setSort(param.buildSort());
        List<Translation> translationList = mongoTemplate.find(query.with(pageable), Translation.class);

        PageResponseDTO<Translation> pageResponseData = new PageResponseDTO<>();
        pageResponseData.setContent(translationList, param.getCurrent(), param.getSize(), total.intValue(), totalPage);
        return pageResponseData;

    }

    /**
     * 通过appCode统计翻译的数量
     *
     * @param appCode
     * @return
     */
    public long countByAppCode(String appCode) {
        Criteria criteria = new Criteria();
        if (org.apache.commons.lang3.StringUtils.isNotEmpty(appCode)) {
            criteria.and("appCode").is(appCode);
        }
        Query query = new Query();
        query.addCriteria(criteria);
        return mongoTemplate.count(query, Translation.class);
    }

    public Map<String,String> getTranslationByLanguageType(String languageType){
        Map<String, String> languageMap = commonSiteMemoryManager.getTranslationByLanguageType(languageType);
        return languageMap;
    }

    /**
     * 从I18N查询key对应的值
     *
     * @return
     */
    public String getValueFromI18n(String key) {
        String languageType = UserThreadLocalManager.getUserLanguage();
        return this.getValueFromI18nByLanguage(key, languageType);
    }

    public String getValueWithParamFromI18n(String key, Object... arguments){
        String languageType = UserThreadLocalManager.getUserLanguage();
        String translate = this.getValueFromI18nByLanguage(key, languageType);
        List<String> params = new ArrayList<>();
        for (Object object : arguments){
            if (object instanceof List){
                List<String> argumentList = (List<String>) object;
                if (!CollectionUtils.isEmpty(argumentList)){
                    for (String argument : argumentList){
                        String valueFromI18n = this.getValueFromI18n(argument);
                        params.add(valueFromI18n);
                    }
                }
            }else {
                String valueFromI18n = this.getValueFromI18n(object.toString());
                params.add(valueFromI18n);
            }

        }
        if (!StringUtils.isEmpty(translate)) {
            FormattingTuple ft = MessageFormatter.arrayFormat(translate, params.toArray());
            translate = ft.getMessage();
        }
        return translate;
    }

    /**
     * 从I18N获取指定语言的翻译
     *
     * @param key
     * @param languageType
     * @return
     */
    public String getValueFromI18nByLanguage(String key, String languageType) {
        return this.getLocalI18nValue(key, languageType);
    }

    /**
     * 从I18N批量查询key对应的值
     *
     * @param keys
     * @returntyp
     */
    public Map<String, String> batchGetValueFromI18N(List<String> keys, String languageType) {
        if (StringUtils.isEmpty(languageType)) {
            languageType = UserThreadLocalManager.getUserLanguage();
        }
        Map<String, String> values;
        values = this.batchGetLocalI18nValue(keys, languageType);

        if (CollectionUtils.isEmpty(values)) {
            return new HashMap<>(1);
        }
        return values;
    }

    /**
     * 使用默认文件自动进行初始化
     *
     * @param
     */
    public void initWithDefault() {

        String path = null;
        InputStream inputStream = null;
        InputStreamReader reader = null;

        try {
            path = System.getProperty("user.dir");
            path = path + Constant.TRANSLATION_INIT_FILE;
            rmsLogService.info(null,"translation系统参数文件路径:{}", path);
            File file = new File(path);
            if (file.exists()) {
                inputStream = new PathResource(path).getInputStream();
            } else {
                inputStream = I18nService.class.getResourceAsStream(Constant.TRANSLATION_INIT_FILE);
                rmsLogService.info(null,"translationInit不存在外部文件,使用内部文件");
            }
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
        } catch (IOException e) {
            throw new RMSException(ResultCode.FAILED.getCode(), "Translation init io error");
        } catch (Exception e) {
            throw new RMSException(ResultCode.FAILED.getCode(), "Translation init error");
        } finally {
            try {
                if (reader != null) {
                    reader.close();
                }
            } catch (IOException e) {
                rmsLogService.error(null,"Translation init reader close error");
            }
            try {
                if (inputStream != null) {
                    inputStream.close();
                }
            } catch (IOException e) {
                rmsLogService.error(null,"Translation init io close error");
            }
        }

    }

    /**
     * 获取本地文件中的翻译值
     *
     * @param languageType
     * @param key
     * @return
     */
    private String getLocalI18nValue(String key, String languageType) {
//        boolean flag = true;
//        try {
//            LimitValidationDTO limitValidationDTO = systemInfoService.checkLanguage(languageType);
//            if(limitValidationDTO != null && !limitValidationDTO.isValid()){
//                rmsLogService.error(null,"获取翻译失败:{}",limitValidationDTO.getMessage());
//                flag = false;
//            }
//        }catch (Exception e){
//            rmsLogService.error(null,"获取翻译失败:{}",e.getMessage());
//            flag = false;
//        }
//        if(!flag){
//            return key;
//        }
        Map<String,Map<String,String>> translationDetail = commonSiteMemoryManager.getTranslationDetail();
        if (CollectionUtils.isEmpty(translationDetail)) {
            return key;
        }
        Map<String, String> languageMap = translationDetail.get(languageType);
        if (CollectionUtils.isEmpty(languageMap)) {
            languageMap = translationDetail.get(defaultLanguageType);
        }
        if (CollectionUtils.isEmpty(languageMap)) {
            return key;
        }
        String value = languageMap.get(key);
        if (value != null) {
            return value;
        }
        return key;
    }

    /**
     * 获取本地文件中的翻译值
     *
     * @param languageType
     * @param keys
     * @return
     */
    private Map<String, String> batchGetLocalI18nValue(List<String> keys, String languageType) {
        Map<String,Map<String,String>> translationDetail = commonSiteMemoryManager.getTranslationDetail();
        if (CollectionUtils.isEmpty(translationDetail)) {
            return null;
        }
        boolean flag = true;
//        try {
//            LimitValidationDTO limitValidationDTO = systemInfoService.checkLanguage(languageType);
//            if(limitValidationDTO != null && !limitValidationDTO.isValid()){
//                rmsLogService.error(null,"获取翻译失败:{}",limitValidationDTO.getMessage());
//                flag = false;
//            }
//        }catch (Exception e){
//            rmsLogService.error(null,"获取翻译失败:{}",e.getMessage());
//            flag = false;
//        }
//        if(!flag){
//            return null;
//        }
        Map<String, String> languageMap = translationDetail.get(languageType);
        if (CollectionUtils.isEmpty(languageMap)) {
            languageMap = translationDetail.get(defaultLanguageType);
        }
        if (CollectionUtils.isEmpty(languageMap)) {
            return null;
        }
        if (!CollectionUtils.isEmpty(keys)) {
            Map<String, String> valueMap = new HashMap<>();
            String value;
            for (String key : keys) {
                value = languageMap.get(key);
                if (value == null) {
                    valueMap.put(key, key);
                } else {
                    valueMap.put(key, value);
                }
            }
            return valueMap;
        }
        return null;
    }

    /**
     * 加载翻译
     */
    public void translationInIt() {
        rmsLogService.debug(null,"准备加载中台翻译!");
        //优先加载远程翻译
//        Map<String, Map<String, String>> translationMap = this.getTranslationByAppCodeFromI18N();
        this.initWithDefault();
        List<LanguageType> dbLanguages = languageTypeRepository.findAll();
        dbLanguages.forEach(l->{
            commonSiteMemoryManager.getTranslationDetail().putIfAbsent(l.getCode(),new HashMap<>());
        });
        //merge自定义的文件
        Map<String, Map<String, String>> translationMap = getTranslationByAppCode(APP_CODE);
        Map<String,Map<String,String>> translationDetail = commonSiteMemoryManager.getTranslationDetail();
        if (null != translationMap) {
            for (Map.Entry<String, Map<String, String>> entry : translationMap.entrySet()) {
                if (null != entry.getValue()) {
                    Map<String, String> transMap = translationDetail.get(entry.getKey());
                    if (null != transMap) {
                        for (Map.Entry<String, String> entry2 : entry.getValue().entrySet()) {
                            transMap.put(entry2.getKey(), entry2.getValue());
                        }
                        translationDetail.put(entry.getKey(), transMap);
                    }
                }
            }
        }
        rmsLogService.info(null,"成功加载翻译!");
        List<String> codes = Arrays.asList("zh-CN","en-US");
        List<LanguageType> languageTypes = languageTypeRepository.findAllByCodes(codes);
        if(CollectionUtils.isEmpty(languageTypes)){
            languageTypes = new ArrayList<>();
            LanguageType e = new LanguageType();
            e.setName("English");
            e.setCode("en-US");
            languageTypes.add(e);
            LanguageType c = new LanguageType();
            c.setName("简体中文");
            c.setCode("zh-CN");
            languageTypes.add(c);
            languageTypeRepository.saveAll(languageTypes);
        }
        rmsLogService.debug(null,"初始化语种!");
    }

    /**
     * 加载adapter翻译
     * @param translatePath
     */
    public void initAdapterTranslate(String translatePath){
        if(!StringUtils.isEmpty(translatePath)){
            return;
        }
        rmsLogService.info(null,"adapter翻译文件路径:[{}]", translatePath);
        InputStreamReader reader = null;
        InputStream inputStream = null;
        try {
            File file = new File(translatePath);
            if (!file.exists()) {
                rmsLogService.info(null,"adapter翻译文件不存在");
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
            rmsLogService.error(null,"初始化adapter翻译IO异常，原因[{}]",Util.getExceptionInfo(e));
            throw new RuntimeException(e);
        }catch (Exception e){
            rmsLogService.error(null,"初始化adapter翻译失败，原因[{}]",Util.getExceptionInfo(e));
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
     * 获取适配器定义的翻译
     * @param language
     * @return
     */
    public Map<String, String> getAdapterValueFromI18nByLanguage(Integer siteId, String language) {
        Map<String,Map<String,String>> translationDetail = commonSiteMemoryManager.getTranslationDetail();
        if (CollectionUtils.isEmpty(translationDetail)){
            rmsLogService.debug(siteId, "翻译为空");
            return null;
        }
        boolean flag = true;
        try {
            LimitValidationDTO limitValidationDTO = systemInfoService.checkLanguage(language);
            if(limitValidationDTO != null && !limitValidationDTO.isValid()){
                rmsLogService.error(null,"获取翻译失败:{}",limitValidationDTO.getMessage());
                flag = false;
            }
        }catch (Exception e){
            rmsLogService.error(null,"获取翻译失败:{}",e.getMessage());
            flag = false;
        }
        if(!flag){
            return null;
        }
        Map<String, String> stringStringMap = translationDetail.get(language);
        if(CollectionUtils.isEmpty(stringStringMap)){
            rmsLogService.debug(siteId, "获取语言[{}]翻译为空",language);
            return null;
        }
        Map<String,String> adapterTranslate = new HashMap<>();
        for (String translateKey : stringStringMap.keySet()){
            if (translateKey.startsWith("adapter")){
                adapterTranslate.put(translateKey, stringStringMap.get(translateKey));
            }
        }
        return adapterTranslate;
    }
}
