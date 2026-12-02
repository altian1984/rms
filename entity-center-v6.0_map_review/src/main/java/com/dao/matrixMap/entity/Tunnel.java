package com.dao.matrixMap.entity;

import com.dao.common.ProgramConstant;
import com.dao.common.Program;
import lombok.Data;

import java.io.Serializable;
import java.util.List;
import java.util.Map;

@Data
public class Tunnel implements Serializable {

    private static final long serialVersionUID = 1L;

    @Program(code = "tunnelName",name = "tunnelName",desc = "通道名称")
    private String tunnelName;

    @Program(code = "code",name = "code",desc = "通道code")
    private String code;

    @Program(code = "maxSize",name = "maxSize",desc = "最大车书",type = ProgramConstant.INTEGER)
    private Integer maxSize;

//    private List<String> in;
//
//    private List<String> out;

    @Program(code = "locations",name = "locations",desc = "通道点位",type = ProgramConstant.LIST)
    private List<String> locationIds;

    @Program(code = "giveWayLocationMap",name = "giveWayLocationMap",desc = "避让点",type = ProgramConstant.MAP)
    private Map<String, String> giveWayLocationMap;

    @Program(code = "giveWayRelationMap",name = "giveWayRelationMap",desc = "relation数组,避让路线",type = ProgramConstant.MAP)
    private Map<String, Relation> giveWayRelationMap;

//    private List<Integer> tunnelInUnLockCell;

}
