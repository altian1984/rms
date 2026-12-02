package com.dao.matrixMap.entity;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class CellAngle implements Serializable {

    private static final long serialVersionUID = 1L;

    private String locationId;

    private Integer vehicleAngle;
}
