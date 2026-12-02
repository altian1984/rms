package com.dao.translate;


import com.dao.certificate.dto.LimitValidationDTO;
import com.dao.certificate.service.SystemInfoService;
import com.dao.common.ResultCode;
import com.dao.common.exception.RMSException;
import com.dao.translate.dto.AppLanguageDTO;
import com.dao.translate.entity.AppLanguage;
import com.dao.translate.entity.LanguageType;
import com.dao.util.Util;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * @author wangrifeng
 * @description:
 * @date 2020/03/13
 */
@Service
public class AppLanguageService {

    @Autowired
    private AppLanguageRepository appLanguageRepository;

    @Autowired
    private LanguageTypeService languageTypeService;

    @Autowired
    private SystemInfoService systemInfoService;

    /**
     * 增加或修改
     *
     * @param appLanguage
     */
    public void addOrUpdate(AppLanguage appLanguage) {
        String id = appLanguage.getId();
        String appCode = appLanguage.getAppCode();
        if (StringUtils.isEmpty(appCode)) {
            throw new RMSException(ResultCode.FAILED.getCode(), "AppCode is empty");
        }
        try {
            if(appLanguage.getLanguages() != null){
                for(String language : appLanguage.getLanguages()){
                    LimitValidationDTO limitValidationDTO = systemInfoService.checkLanguage(language);
                    if(limitValidationDTO != null && !limitValidationDTO.isValid()){
                        throw new RMSException(ResultCode.FAILED.getCode(), limitValidationDTO.getMessage());
                    }
                }
            }
        }catch (Exception e){
            throw new RMSException(ResultCode.FAILED.getCode(), "验证异常:{}", Util.getExceptionInfo(e));
        }
        if (StringUtils.isEmpty(id)) {
            this.add(appLanguage);
        } else {
            this.update(appLanguage);
        }
    }

    /**
     * 增加
     *
     * @param appLanguage
     */
    private void add(AppLanguage appLanguage) {
        AppLanguage oldCodeLanguage = appLanguageRepository.getByAppCode(appLanguage.getAppCode());
        if (oldCodeLanguage != null) {
            throw new RMSException(ResultCode.FAILED.getCode(), "AppCode is exist");
        }
        try {
            if(appLanguage.getLanguages() != null){
                for(String language : appLanguage.getLanguages()){
                    LimitValidationDTO limitValidationDTO = systemInfoService.checkLanguage(language);
                    if(limitValidationDTO != null && !limitValidationDTO.isValid()){
                        throw new RMSException(ResultCode.FAILED.getCode(), limitValidationDTO.getMessage());
                    }
                }
            }
        }catch (Exception e){
            throw new RMSException(ResultCode.FAILED.getCode(), "验证异常:{}", Util.getExceptionInfo(e));
        }
        appLanguageRepository.save(appLanguage);
    }

    /**
     * 修改
     *
     * @param appLanguage
     */
    private void update(AppLanguage appLanguage) {
        AppLanguage oldCodeLanguage = appLanguageRepository.getByAppCode(appLanguage.getAppCode());
        if (oldCodeLanguage != null && (!oldCodeLanguage.getAppCode().equals(appLanguage.getId()))) {
            throw new RMSException(ResultCode.FAILED.getCode(), "AppCode is exist");
        }
        try {
            if(appLanguage.getLanguages() != null){
                for(String language : appLanguage.getLanguages()){
                    LimitValidationDTO limitValidationDTO = systemInfoService.checkLanguage(language);
                    if(limitValidationDTO != null && !limitValidationDTO.isValid()){
                        throw new RMSException(ResultCode.FAILED.getCode(), limitValidationDTO.getMessage());
                    }
                }
            }
        }catch (Exception e){
            throw new RMSException(ResultCode.FAILED.getCode(), "验证异常:{}", Util.getExceptionInfo(e));
        }
        AppLanguage oldAppLanguage = appLanguageRepository.getById(appLanguage.getId());
        if (StringUtils.isNotEmpty(appLanguage.getAppName())) {
            oldAppLanguage.setAppName(appLanguage.getAppName());
        }
        if (appLanguage.getLanguages() != null) {
            oldAppLanguage.setLanguages(appLanguage.getLanguages());
        }
        oldAppLanguage.setAppCode(appLanguage.getAppCode());
        //oldAppLanguage.setUpdatedByUser(UserThreadLocalManager.getUserName());
        oldAppLanguage.setUpdateTime(LocalDateTime.now());
        appLanguageRepository.save(oldAppLanguage);
    }

    /**
     * 根据id删除
     *
     * @param id
     */
    public void deleteById(String id) {
        appLanguageRepository.deleteById(id);
    }

    /**
     * 查询全部
     *
     * @return
     */
    public List<AppLanguageDTO> findAllDTO() {
        List<AppLanguage> appLanguages = appLanguageRepository.findAll();
        List<AppLanguageDTO> appLanguageDTOList = new ArrayList<>();
        if (!CollectionUtils.isEmpty(appLanguages)) {
            Map<String, LanguageType> languageTypeMap = languageTypeService.findAllToMap();
            AppLanguageDTO appLanguageDTO;
            for (AppLanguage appLanguage : appLanguages) {
                appLanguageDTO = AppLanguageDTO.parseAppLanguage(appLanguage, languageTypeMap);
                appLanguageDTOList.add(appLanguageDTO);
            }
        }
        return appLanguageDTOList;
    }

    /**
     * 查询全部
     *
     * @return
     */
    public List<AppLanguage> findAll() {
        return appLanguageRepository.findAll();
    }

    /**
     * 查询全部的appCode
     *
     * @return
     */
    public List<String> findAllAppCode() {
        List<AppLanguage> appLanguages = appLanguageRepository.findAll();
        if (!CollectionUtils.isEmpty(appLanguages)) {
            return appLanguages.stream().map(AppLanguage::getAppCode).collect(Collectors.toList());
        }
        return null;
    }

    /**
     * 批量导入,导入时会进行清空操作
     *
     * @param appLanguages
     */
    public void batchImport(List<AppLanguage> appLanguages) {
        appLanguageRepository.deleteAll();
        if (!CollectionUtils.isEmpty(appLanguages)) {
            for(AppLanguage appLanguage : appLanguages){
                boolean flag = true;
                try {
                    if(appLanguage.getLanguages() != null){
                        for(String language : appLanguage.getLanguages()){
                            LimitValidationDTO limitValidationDTO = systemInfoService.checkLanguage(language);
                            if(limitValidationDTO != null && !limitValidationDTO.isValid()){
                                flag = false;
                            }
                        }
                    }
                }catch (Exception e){
                    flag = false;
                }
                if(flag){
                    appLanguageRepository.save(appLanguage);
                }
            }
        }
    }

}
