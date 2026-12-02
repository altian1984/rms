package com.dao.entity.vehicle;

import com.dao.common.Program;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * 容器-基于设备上的储位
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Container implements Serializable {

    private static final long serialVersionUID = 1L;

    //载具唯一id
    @Program(code = "loadUniqueId",name = "loadUniqueId",desc = "载具唯一id")
    private String loadUniqueId;

    //容器内载具
    @Program(code = "loadCode",name = "loadCode",desc = "载具code")
    private String loadCode;

    //容器内载具角度
    @Program(code = "loadAngle",name = "loadAngle",desc = "载具角度")
    private Integer loadAngle;

    //容器内载具类型
    @Program(code = "loadType",name = "loadType",desc = "载具类型")
    private String loadType;

    private String loadModel;

    private String loadTypeName; //前段显示

    //容器类型-设备自身/设备工装
    private String containerType;

    //容器层级 0-代表特殊层级，如工装，抱叉，牵引框等
    private Integer index;
}
