package com.dao.task.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class BlockPathDTO {

    private List<String> blockLocations = new ArrayList<>();

    private Map<String,String> blockLines = new HashMap<>();
}
