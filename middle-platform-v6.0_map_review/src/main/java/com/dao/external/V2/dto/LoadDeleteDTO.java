package com.dao.external.V2.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class LoadDeleteDTO {
    /**
     * 载具编码
     */
    private String loadCode;

    /**
     * 载具类型
     */
    private String loadType;
}
