package com.dao.matrixMap.entity;

import com.dao.common.ProgramConstant;
import com.dao.common.Program;
import lombok.Data;

import java.io.Serializable;
import java.util.List;

@Data
public class SupportType implements Serializable {

    private static final long serialVersionUID = 1L;

    @Program(code = "vehicleType",name = "vehicleType",desc = "小车类型")
    private String vehicleType;

    @Program(code = "vehicleModels",name = "vehicleModels",desc = "小车规格",type = ProgramConstant.LIST)
    private List<String> vehicleModels;

    private List<String> vehicleModelNames; //前端页面显示用

    private Integer size;
}
