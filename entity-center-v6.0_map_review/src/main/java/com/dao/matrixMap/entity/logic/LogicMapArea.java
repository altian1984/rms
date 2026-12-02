package com.dao.matrixMap.entity.logic;

import com.dao.matrixMap.entity.Scope;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Transient;

import java.io.Serializable;
import java.util.Map;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class LogicMapArea implements Serializable {

    private static final long serialVersionUID = 1L;

    private String id;

    private String name;

    private String locationIdPrefix;

    private Map<String,Object> additional;

    private Boolean readOnly;

    @Transient
    private Map<String, Scope> routeMap;
}
