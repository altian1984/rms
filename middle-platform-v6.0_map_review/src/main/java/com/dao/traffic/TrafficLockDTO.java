package com.dao.traffic;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class TrafficLockDTO {

    private String areaCode;
    private String locationId;
    private List<String> uniqueIds;
}
