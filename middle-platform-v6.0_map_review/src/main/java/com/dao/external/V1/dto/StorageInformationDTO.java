package com.dao.external.V1.dto;


import lombok.Data;

import java.util.List;

@Data
public class StorageInformationDTO {
    /**
     * 储位编码
     */
    private String code;
    /**
     *位置
     */
    private String locationId;

    /**
     * 储位类型
     */
    private String storageType;

    /**
     * 类型翻译
     */
    private String storageTypeName;

    /**
     * 储位上的载具
     */
    List<StorageLoadInfoDTO> storageLoadInfoDTOList;
}
