package com.dao.sso.dto.request;

import lombok.Data;

/**
 * @author zhuyc
 * @description: 仓库分页查询条件
 * @date 2019-09-29 15:00
 */
@Data
public class WarehouseRequestDTO {

    /**
     * 仓库编码
     */
    private String code;

    /**
     * 仓库名称
     */
    private String name;
}
