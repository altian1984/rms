package com.dao.sso.dto.response;

import com.dao.sso.entity.AdminType;
import com.dao.sso.entity.Environment;
import com.dao.sso.entity.Site;
import com.dao.sso.entity.UserType;
import lombok.Data;

import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * @author wangrifeng
 * @description:
 * @date 2019-05-28 16:51
 */
@Data
public class UserDTO {

    private String id;
    private String username;
    private String password;
    private String language;
    private String createDate;
    private String updateDate;
    private Site currentSite;
    private Map<String,Site> currentSiteMap;
    private String email;
    private String description;
    private Boolean disable;
    private List<Environment> environments;
    private List<Site> sites;
    /**
     * 用户设置的时区
     */
    private String userTimeZone;

    /**
     * 授权的菜单key
     */
    private Set<String> authorityKeys;

    /**
     * 角色时间戳
     */
    private List<RoleTimestampCodeDTO> roleCodes;

    private AdminType adminType;

    private Integer level;

    private UserType userType;
}
