package com.dao.translate.dto;


import com.dao.translate.entity.AppLanguage;
import com.dao.translate.entity.LanguageType;
import lombok.Data;
import org.springframework.util.CollectionUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * @author wangrifeng
 * @description:
 * @date 2020/03/13
 */
@Data
public class AppLanguageDTO {
    private String appName;
    private String appCode;
    private List<LanguageTypeDTO> languages;

    /**
     * 根据appLanguage进行DTO转换
     * @param appLanguage
     * @param languageTypeMap
     * @return
     */
    public static AppLanguageDTO parseAppLanguage(AppLanguage appLanguage, Map<String, LanguageType> languageTypeMap){
        AppLanguageDTO appLanguageDTO = new AppLanguageDTO();
        appLanguageDTO.setAppName(appLanguage.getAppName());
        appLanguageDTO.setAppCode(appLanguage.getAppCode());
        List<String> codeList = appLanguage.getLanguages();
        if (!CollectionUtils.isEmpty(codeList)){
            LanguageType languageType;
            List<LanguageTypeDTO> languageTypeDTOS = new ArrayList<>();
            LanguageTypeDTO languageTypeDTO;
            for (String code : codeList) {
                languageType = languageTypeMap.get(code);
                languageTypeDTO = new LanguageTypeDTO();
                languageTypeDTO.setCode(code);
                if (languageType!=null){
                    languageTypeDTO.setName(languageType.getName());
                    languageTypeDTO.setIcon(languageType.getIcon());
                }
                languageTypeDTOS.add(languageTypeDTO);
            }
            appLanguageDTO.setLanguages(languageTypeDTOS);
        }
        return appLanguageDTO;
    }
}
