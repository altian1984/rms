package com.dao.matrixMap.entity;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.List;

/**
 * @author wangrifeng
 * @description:
 * @date 2020/04/15
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class StoreCellDTO implements Serializable {

    private String locationId;

    private StoreCellType storeCellType;

    private List<String> deepOutLocation;

    private List<String> outLocations;

    private List<String> inLocations;

    private String deepLocationId;
}