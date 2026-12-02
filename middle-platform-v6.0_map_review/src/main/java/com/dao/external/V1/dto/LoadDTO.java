package com.dao.external.V1.dto;

import lombok.Data;

import javax.validation.constraints.NotBlank;

import javax.validation.constraints.NotNull;

@Data
public class LoadDTO {
    /**
     * 载具点位
     */
    @NotBlank
    private String locationId;

    /**
     * 载具唯一Id
     */
    @NotNull
    private String id;

    /**
     * 是否可用
     */
    @NotBlank
    private Boolean disabled = false;

}
