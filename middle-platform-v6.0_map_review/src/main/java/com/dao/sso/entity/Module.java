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
public class Module implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    private String id;
    private String appCode;
    private String moduleName;
    private String moduleType;
    private String baseContext;
    private Boolean status;
    private List<Menu> menu;

}
