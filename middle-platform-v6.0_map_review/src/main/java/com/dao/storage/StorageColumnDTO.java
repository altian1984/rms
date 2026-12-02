package com.dao.storage;

import lombok.Data;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Data
public class StorageColumnDTO {

    private String lCode;//landWayCode
    private String tCode;//tunnelCode
    private String lId;//locationId
    private String sm;//storageModel
    private Boolean disabled;//禁用
    private Integer va;//vehicleAngle
    private Integer sa;//storageAngle
    private Integer uq = 0;//used storage quantity
    private Integer tq = 0;//total storage quantity
    private Integer ox = 0;
    private Integer oy = 0;
    private String tmpId;
    private List<String> sCodes = new ArrayList<>();
    Map<String,Object> additional = new HashMap<>();

    public StorageColumnDTO(String lCode, String lId, String sm, Boolean disabled, Integer va, Integer sa,Integer ox,Integer oy,String tmpId) {
        this.lCode = lCode;
        this.lId = lId;
        this.sm = sm;
        this.disabled = disabled;
        this.va = va;
        this.sa = sa;
        this.ox = ox;
        this.oy = oy;
        this.tmpId = tmpId;
    }
}
