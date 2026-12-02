package com.dao.traffic.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class PathSearchDTO implements Serializable {

    private static final long serialVersionUID = 1L;
    private String vehicleCode;
    private String vehicleType;
}
