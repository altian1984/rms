package com.dao.sso.entity;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.List;
import java.util.Map;

/**
 * @author zhuyc
 * @description: app权限菜单资源实体类
 * @date 2019-09-23 15:00
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class AuthorityMenuResource implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 标识
     */
    private String key;

    /**
     * 标签
     */
    private String label;

    /**
     * 描述
     */
    private String description;

    /**
     * 子菜单
     */
    private List<AuthorityMenuResource> children;

    private String name;

    private String icon;

    private List<Map<String, String>> additionalInfo;
}
