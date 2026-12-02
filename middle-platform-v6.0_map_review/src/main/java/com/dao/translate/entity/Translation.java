package com.dao.translate.entity;

import com.dao.entity.common.BaseEntity;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;

import java.util.Map;

/**
 * @author wangrifeng
 * @description:
 * @date 2020/02/11
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class Translation extends BaseEntity {

    @Id
    private String id;

    private String appCode;

    private String languageKey;

    private Map<String, String> languageMap;

    private String remake;

    private String version;

    public Translation(String appCode, String languageKey, Map<String, String> languageMap) {
        this.appCode = appCode;
        this.languageKey = languageKey;
        this.languageMap = languageMap;
        this.createId(appCode,languageKey);
    }

    public void createId(String appCode, String languageKey){
        this.id = "A"+appCode+"_L"+languageKey;
    }
}
