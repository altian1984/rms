package com.dao.task.entity;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.List;
import java.util.Map;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class TaskBuildParam implements Serializable {

    private static final long serialVersionUID = 1L;

    private String startLocation;

    private String targetLocation;

    private List<String> blockLocations;

    private Map<String,String> blockRelations;

    Map<String, Double> vehiclesStopCellCosts;
}
