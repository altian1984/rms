package com.dao.external.V2.dto;

import com.mongodb.BasicDBObject;
import com.dao.matrixMap.entity.Cell;
import lombok.Data;

import java.util.List;
import java.util.Map;

@Data
public class MatrixMapDTO {
    private String id;
    private String name;
    private String desc;
    private Integer siteId;
    private String eVer;
    private String mVer;
    private Boolean activeFlag = false;
    private Map<String, Cell> cellMap;
    private List<LogicMapDTO> logicAreaList;
    private Map<String, BasicDBObject> transform;

    public MatrixMapDTO(String id, String name, String desc, Integer siteId, String eVer, String mVer, Boolean activeFlag, Map<String, Cell> cellMap, Map<String, BasicDBObject> transform) {
        this.id = id;
        this.name = name;
        this.desc = desc;
        this.siteId = siteId;
        this.eVer = eVer;
        this.mVer = mVer;
        this.activeFlag = activeFlag;
        this.cellMap = cellMap;
        this.transform = transform;
    }
}
