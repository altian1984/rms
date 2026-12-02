package com.dao.matrixMap.entity.logic;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class InterSite implements Serializable {

    private static final long serialVersionUID = 1L;

    private Integer cellId;

    private Boolean isTrafficCell = false;

    private List<InterSiteIp> ip;
}
