package com.dao.dto.base;

import com.dao.common.Program;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 基础dto
 */
@NoArgsConstructor
@AllArgsConstructor
@Data
public class BaseDTO {
    /**
     * siteId
     */
    @Program(code = "siteId",name = "siteId",desc = "区域id")
    Integer siteId;
    /**
     * 适配器
     */
    //String adapterType;
}
