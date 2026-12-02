package com.dao.matrixMap.entity.logic;

import lombok.Data;

import java.io.Serializable;
import java.util.List;

@Data
public class FreeModeMap implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 连接区名称
     */
    private String name;

    /**
     * 连接区点位
     */
    private List<Integer> cellIds;


}
