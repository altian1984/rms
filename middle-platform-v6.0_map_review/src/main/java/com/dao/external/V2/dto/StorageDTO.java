package com.dao.external.V2.dto;

import com.dao.entity.storage.StorageType;
import lombok.Data;

import javax.validation.constraints.NotBlank;

@Data
public class StorageDTO {

    /**
     * 储位唯一Id
     */
    @NotBlank
    private String storageCode;

    /**
     * 点位
     */
    @NotBlank
    private String locationCode;

    /**
     * 储位类型
     * @see StorageType
     */
    @NotBlank
    private String storageType;
}
