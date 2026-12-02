package com.dao.external.V2.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class LoadSpecificationDTO {
    /**
     * 载具规格编码
     */
    private String loadSpecificationCode;

    /**
     * 载具规格名称
     */
    private String loadSpecificationName;

    /**
     * 载具类型
     */
    private String loadType;
}
