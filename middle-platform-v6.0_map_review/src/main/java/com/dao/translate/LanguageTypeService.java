package com.dao.translate;


import com.dao.certificate.dto.LimitValidationDTO;
import com.dao.certificate.service.SystemInfoService;
import com.dao.common.ResultCode;
import com.dao.common.exception.RMSException;
import com.dao.interceptor.UserThreadLocalManager;
import com.dao.memory.CommonSiteMemoryManager;
import com.dao.translate.entity.LanguageType;
import com.dao.util.Util;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * @author wangrifeng
 * @description:
 * @date 2020/03/11
 */
@Service
public class LanguageTypeService {
    @Autowired
    private LanguageTypeRepository languageTypeRepository;

    @Autowired
    private CommonSiteMemoryManager commonSiteMemoryManager;

    @Autowired
    private SystemInfoService systemInfoService;

    /**
     * 新增或修改
     *
     * @param languageType
     */
    public void addOrUpdate(LanguageType languageType) {
        String id = languageType.getId();
        if (StringUtils.isEmpty(languageType.getCode())) {
            throw new RMSException(ResultCode.FAILED.getCode(), "Code is empty");
        }
        try {
            LimitValidationDTO limitValidationDTO = systemInfoService.checkLanguage(languageType.getCode());
            if(limitValidationDTO != null && !limitValidationDTO.isValid()){
                throw new RMSException(ResultCode.FAILED.getCode(), limitValidationDTO.getMessage());
            }
        }catch (Exception e){
            throw new RMSException(ResultCode.FAILED.getCode(), "验证异常:{}", Util.getExceptionInfo(e));
        }
        if (StringUtils.isEmpty(id)) {
            this.add(languageType);
        } else {
            this.update(languageType);
        }
    }

    /**
     * 新增一个语言种类
     *
     * @param languageType
     */
    private void add(LanguageType languageType) {
        LanguageType oldLanguageType = languageTypeRepository.getByCode(languageType.getCode());
        if (oldLanguageType != null) {
            throw new RMSException(ResultCode.FAILED.getCode(), "Code is exist");
        }
        try {
            LimitValidationDTO limitValidationDTO = systemInfoService.checkLanguage(languageType.getCode());
            if(limitValidationDTO != null && !limitValidationDTO.isValid()){
                throw new RMSException(ResultCode.FAILED.getCode(), limitValidationDTO.getMessage());
            }
        }catch (Exception e){
            throw new RMSException(ResultCode.FAILED.getCode(), "验证异常:{}", Util.getExceptionInfo(e));
        }
        languageTypeRepository.save(languageType);
        commonSiteMemoryManager.getTranslationDetail().putIfAbsent(languageType.getCode(),new HashMap<>());
    }

    /**
     * 修改语言种类
     *
     * @param languageType
     */
    private void update(LanguageType languageType) {
        LanguageType oldCodeLanguageType = languageTypeRepository.getByCode(languageType.getCode());
        if (oldCodeLanguageType != null && (!oldCodeLanguageType.getId().equals(languageType.getId()))) {
            throw new RMSException(ResultCode.FAILED.getCode(), "Code Is Exist");
        }
        try {
            LimitValidationDTO limitValidationDTO = systemInfoService.checkLanguage(languageType.getCode());
            if(limitValidationDTO != null && !limitValidationDTO.isValid()){
                throw new RMSException(ResultCode.FAILED.getCode(), limitValidationDTO.getMessage());
            }
        }catch (Exception e){
            throw new RMSException(ResultCode.FAILED.getCode(), "验证异常:{}", Util.getExceptionInfo(e));
        }
        LanguageType oldLanguage = languageTypeRepository.getById(languageType.getId());
        if (languageType.getName() != null) {
            oldLanguage.setName(languageType.getName());
        }
        if (languageType.getIcon() != null) {
            oldLanguage.setIcon(languageType.getIcon());
        }
        oldLanguage.setCode(languageType.getCode());
        oldLanguage.setUpdatedByUser(UserThreadLocalManager.getUserName());
        oldLanguage.setUpdateTime(LocalDateTime.now());
    }

    /**
     * 根据id进行删除
     *
     * @param id
     */
    public void deleteById(String id) {
        LanguageType languageType = languageTypeRepository.getById(id);
        if(languageType != null){
            deleteSysLangByCode(languageType.getCode());
        }
    }

    /**
     * 批量导入,导入前会清空全部
     */
    public void batchImport(List<LanguageType> languageTypeList) {
        languageTypeRepository.deleteAll();
        if (!CollectionUtils.isEmpty(languageTypeList)) {
            for(LanguageType languageType : languageTypeList){
                try {
                    LimitValidationDTO limitValidationDTO = systemInfoService.checkLanguage(languageType.getCode());
                    if(limitValidationDTO != null && !limitValidationDTO.isValid()){
                        continue;
                    }
                }catch (Exception e){
                    continue;
                }
                languageTypeRepository.save(languageType);
            }
            List<LanguageType> results = findAll();
            results.forEach(l->{
                commonSiteMemoryManager.getTranslationDetail().putIfAbsent(l.getCode(),new HashMap<>());
            });
        }
    }

    /**
     * 查询全部
     *
     * @return
     */
    public List<LanguageType> findAll() {
        List<LanguageType> languageTypes = languageTypeRepository.findAll();
        boolean hasEn = false;
        boolean hasZh = false;
        for(LanguageType languageType : languageTypes){
            if(languageType.getCode().equals("en-US")){
                hasEn = true;
            }
            if(languageType.getCode().equals("zh-CN")){
                hasZh = true;
            }
        }
        if(!hasEn){
            LanguageType e = new LanguageType();
            e.setName("English");
            e.setCode("en-US");
            LanguageType result = languageTypeRepository.save(e);
            languageTypes.add(result);
        }
        if(!hasZh){
            LanguageType c = new LanguageType();
            c.setName("简体中文");
            c.setCode("zh-CN");
            LanguageType result = languageTypeRepository.save(c);
            languageTypes.add(result);
        }

        return languageTypes;
    }

    /**
     * 查询全部语言类型并转为map
     *
     * @return
     */
    public Map<String, LanguageType> findAllToMap() {
        List<LanguageType> languageTypeList = findAll();
        Map<String, LanguageType> languageTypeMap = new HashMap<>();
        if (!CollectionUtils.isEmpty(languageTypeList)) {
            languageTypeList.forEach(item -> languageTypeMap.put(item.getCode(), item));
        }
        return languageTypeMap;
    }

    /**
     * 根据id删除新增语种
     * @param code
     */
    public void deleteSysLangByCode(String code) {
        if(!code.equals("en-US") && !code.equals("zh-CN")){
            languageTypeRepository.deleteByCode(code);
            commonSiteMemoryManager.getTranslationDetail().remove(code);
        }else{
            throw new RMSException(ResultCode.FAILED.getCode(), "Can not delete default language type");
        }

    }
}
