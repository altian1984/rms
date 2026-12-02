package com.dao.scene.custom.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CustomTargetParamDTO {

    private String key;

    private String label;

    private List<CustomParamDTO> customTaskDTOS;

}
