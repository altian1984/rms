package com.dao.resource.dto;

import lombok.Data;

import java.util.List;

@Data
public class ResourceImportDTO {
    private List<String> importJson;


    private String className;
}
