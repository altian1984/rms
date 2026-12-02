package com.dao.external.V2.dto;

import com.dao.matrixMap.entity.RestCell;
import com.dao.matrixMap.entity.charger.MapCharger;
import lombok.Data;

import java.util.List;
import java.util.Map;

@Data
public class LogicMapDTO {
    private Integer id;
    private String name;
    private Map<String, ScopeDTO> routeMap;
    private List<RestCell> restLocations;
    private List<String> safeAreaLocationIds;
    private List<MapCharger> chargerList;

    public LogicMapDTO(Integer id, String name, List<RestCell> restCells, List<String> safeAreaCellIds, List<MapCharger> chargerList) {
        this.id = id;
        this.name = name;
        this.restLocations = restCells;
        this.safeAreaLocationIds = safeAreaCellIds;
        this.chargerList = chargerList;
    }
}
