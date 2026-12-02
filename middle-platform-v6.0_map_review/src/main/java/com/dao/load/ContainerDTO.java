package com.dao.load;

import lombok.Data;

@Data
public class ContainerDTO {
    /**
     * 载具code
     */
    //容器内载具
    private String loadCode;

    //载具唯一id
    private String loadUniqueId;

    /**
     * 载具角度
     */
    //容器内载具角度
    private Integer loadAngle;

    //容器层级 0-代表特殊层级，如工装，抱叉，牵引框等
    private Integer index;
}
