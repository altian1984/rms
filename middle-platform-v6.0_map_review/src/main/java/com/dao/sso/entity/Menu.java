package com.dao.sso.entity;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;

import java.io.Serializable;
import java.util.List;
import java.util.Map;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class Menu implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    private String id;
    private String label;
    private String treeId;
    private String appId;
    private String name;
    private String parentId;
    private String icon;
    private String key;
    private Integer sortId;
    private Boolean hideInMenu;
    private List<Menu> children;
    private List<String> authority;
    private List<Map<String, String>> additionalInfo;
}
