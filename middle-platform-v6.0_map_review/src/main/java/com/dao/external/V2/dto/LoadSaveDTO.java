package com.dao.external.V2.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class LoadSaveDTO {
    /**
     * 载具编码
     */
    private String loadCode;

    /**
     * 载具类型
     */
    private String loadType;

    /**
     * 载具角度
     */
    private Integer loadAngle;

    /**
     * 载具规格编码
     */
    private String loadSpecificationCode;

    /**
     * 储位编码（载具放置的位置）
     */
    private String storageCode;
}
