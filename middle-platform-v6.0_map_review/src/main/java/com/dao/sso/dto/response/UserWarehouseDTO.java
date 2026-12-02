package com.dao.sso.dto.response;

import lombok.Data;

import java.util.List;

/**
 * @author zhuyc
 * @description: 用户仓库DTO类
 * @date 2019-09-29 15:00
 */
@Data
public class UserWarehouseDTO {

    private String userId;

    private List<WarehouseStatusDTO> warehouseList;
}
