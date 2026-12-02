package com.dao.translate.dto;

import com.dao.translate.entity.Translation;
import lombok.Data;
import org.springframework.util.CollectionUtils;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * @author wangrifeng
 * @description:
 * @date 2020/02/12
 */

@Data
public class TranslationDTO {

    private String Id;

    private String appCode;

    private String languageKey;

    private Map<String, String> languageMap;

    public static TranslationDTO buildTranslationDTO(Translation translation, List<String> languageTypes) {
        TranslationDTO translationDTO = new TranslationDTO();
        translationDTO.setId(translation.getId());
        translationDTO.setAppCode(translation.getAppCode());
        translationDTO.setLanguageKey(translation.getLanguageKey());

        Map oldLanguageMap = translation.getLanguageMap();
        if (CollectionUtils.isEmpty(languageTypes)) {
            translationDTO.setLanguageMap(oldLanguageMap);
        } else {
            Map newLanguageMap = new HashMap();
            for (String languageType : languageTypes) {
                newLanguageMap.put(languageType, oldLanguageMap.get(languageType));
            }
            translationDTO.setLanguageMap(newLanguageMap);
        }

        return translationDTO;
    }
}
