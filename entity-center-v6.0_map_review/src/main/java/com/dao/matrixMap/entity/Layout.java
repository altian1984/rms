package com.dao.matrixMap.entity;

import com.dao.common.ProgramConstant;
import com.dao.common.Program;
import com.dao.entity.common.BaseEntity;
import com.dao.matrixMap.entity.logic.AutomaticDoor;
import com.dao.matrixMap.entity.logic.Elevator;
import com.dao.matrixMap.entity.logic.LogicMap;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Transient;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.stereotype.Component;

import java.io.Serializable;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Document(collection = "DaoLayout")
@Component("DaoLayout")
public class Layout extends BaseEntity implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    private String id;

    private String name;

    private Integer siteId;

    @Program(code = "elevatorList", name = "elevatorList", desc = "elevator数组", type = ProgramConstant.LIST)
    private List<Elevator> elevatorList;

    private Map<String, LogicMap> areaList;

    @Program(code = "activeFlag",name = "activeFlag",desc = "是否激活",type = ProgramConstant.BOOLEAN)
    private Boolean activeFlag = false;

    /**
     * key=nvaid+mapId
     */
    @Transient
    private Map<String, Cell> naviCellMap = new ConcurrentHashMap<>();

    /**
     * key=location
     */
    @Transient
    private Map<String, SysCell> sysCellMap = new ConcurrentHashMap<>();

    private String locationIdPrefix;

    private Map<String,Object> additional;
}
