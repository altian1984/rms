package com.dao.external.V2.dto;

import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;

@Data
public class LoadDTO {
    /**
     * 载具点位
     */
    @NotBlank
    private String locationCode;

    /**
     * 载具编码
     */
    @NotNull
    private String loadCode;

    /**
     * 载具类型
     */
    @NotNull
    private String loadType;
    /**
     * 是否可用
     */
    @NotBlank
    private Boolean disabled = false;

}
