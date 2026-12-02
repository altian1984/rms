package com.dao.resource.entity;


import com.dao.common.ProgramConstant;
import com.dao.common.Program;
import lombok.Data;
import org.springframework.data.annotation.Transient;

import java.io.Serializable;
import java.util.List;

@Data
public class AppointResource implements Serializable {

    private static final long serialVersionUID = 1L;

    //资源code
    @Program(code = "code",name = "code",desc = "资源code",type = ProgramConstant.LIST)
    private List<String> code;

    //变量类型 组或实际属性
    @Program(code = "paramType",name = "paramType",desc = "变量类型-组或实际属性")
    private String paramType;

    //资源类别
    @Program(code = "type",name = "type",desc = "资源类别")
    private String type;

    @Transient
    private List<String> needFindTypes;
}
