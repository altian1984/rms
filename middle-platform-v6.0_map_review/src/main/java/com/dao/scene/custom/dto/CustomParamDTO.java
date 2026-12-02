package com.dao.scene.custom.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CustomParamDTO {

    private String code;

    private String name;

    private List<String> ids;

    private List<String> types;

}
