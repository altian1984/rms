package com.dao.sso.dto.response;

import lombok.Data;

import java.util.List;

/**
 * @author zhuyc
 * @description: 仓库角色DTO类
 * @date 2019-09-29 15:00
 */
@Data
public class WarehouseRoleDTO {

    private String userId;

    private String warehouseCode;

    private List<String> roleIds;
}
