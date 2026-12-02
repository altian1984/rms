package com.dao.matrixMap.entity.logic;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.List;
import java.util.Map;

/**
 * @author：wangrifeng
 * @date: 2020/5/6
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class HoisterLogicLocation implements Serializable {

    private static final long serialVersionUID = 1L;

    private List<ElevatorLocation> doors;

    private Map<String,String> interiorCell;

    private Integer floorNumber;

}
