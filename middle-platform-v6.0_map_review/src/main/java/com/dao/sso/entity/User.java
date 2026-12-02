package com.dao.sso.entity;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Transient;

import java.io.Serializable;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class User implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    private String id;
    /**
     * 用户名
     */
    private String username;
    /**
     * 密码
     */
    private String password;
    /**
     * 语言
     */
    private String language;
    /**
     * 语言
     */
    private String languageName;
    /**
     * 创建时间
     */
    private String createDate;
    /**
     * 修改时间
     */
    private String updateDate;

    /**
     * 场景site
     */
    private Map<String,Integer> currentSiteMap;
    /**
     * 邮箱
     */
    private String email;

    /**
     * 描述
     */
    private String description;

    /**
     * 可不可用
     */
    private Boolean disable = false;

    /**
     * 用户设置的时区
     */
    private String userTimeZone;

    /**
     * 令牌 key-appId, value-token
     */
    private Map<String, String> appTokenMap;

    private String token;

    private AdminType adminType;

    private Integer level;

    private UserType userType;

    private LoginTerminalType loginTerminalType;

    private Long expireDate;

    @Transient
    private List<Site> sites;

    @Transient
    private List<String> roles;

    public void changeSite(String scene,Integer siteId){
        if(currentSiteMap == null){
            currentSiteMap = new HashMap<>();
        }
        currentSiteMap.put(scene,siteId);
    }

}