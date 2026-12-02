package com.dao.sso.entity;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;

import java.io.Serializable;
import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class App implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键
     */
    @Id
    private String id;

    /**
     * app名称
     */
    private String appName;

    /**
     * app代号
     */
    private AppCode appCode;

    /**
     * app地址
     */
    private String appUrl;

    /**
     * app描述
     */
    private String description;

    /**
     * 附加信息
     */
    private List<AdditionalInfo> additionalInfos;

    public App(AppCode appCode, String appUrl){
        this.appCode = appCode;
        this.appUrl = appUrl;
    }

}
