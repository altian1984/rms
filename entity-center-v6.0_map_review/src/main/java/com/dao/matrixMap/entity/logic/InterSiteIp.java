package com.dao.matrixMap.entity.logic;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class InterSiteIp implements Serializable {

    private static final long serialVersionUID = 1L;

    private Integer direction;

    private String value;
}
