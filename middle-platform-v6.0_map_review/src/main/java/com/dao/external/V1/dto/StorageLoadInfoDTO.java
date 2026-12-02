package com.dao.external.V1.dto;

import lombok.Data;

@Data
public class StorageLoadInfoDTO {
    /**
     * 载具类型
     */
    private String loadType;

    /**
     * 载具类型翻译
     */
    private String loadTypeName;

    /**
     * 载具编码
     */
    private String loadCode;
}
