package com.dao.traffic.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.List;

/**
 * @author：wangrifeng
 * @date: 2020/3/24
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class PathActionTaskUIDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 小车ID(vehicleCode)
     */
    private String v;

    /**
     * 路径点位ID集合
     */
    private List<String> c;

    /**
     * 小车执行中的路径起点(起点之前都是已走完的路径)
     */
    private Integer si;

    /**
     * 小车执行中的路径终点(终点之后都是未锁格的路径)
     */
    private Integer ei;


}
