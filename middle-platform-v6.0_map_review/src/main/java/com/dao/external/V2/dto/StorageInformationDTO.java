package com.dao.external.V2.dto;


import lombok.Data;

import java.util.List;

@Data
public class StorageInformationDTO {
    /**
     * 储位编码
     */
    private String storageCode;
    /**
     *位置
     */
    private String locationCode;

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
