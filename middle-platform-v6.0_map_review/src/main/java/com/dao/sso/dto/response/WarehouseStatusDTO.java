package com.dao.sso.dto.response;

import com.dao.sso.entity.Warehouse;
import lombok.Data;

/**
 * @author zhuyc
 * @description: 仓库状态DTO类
 * @date 2019-09-29 15:00
 */
@Data
public class WarehouseStatusDTO {

    /**
     * 仓库编码
     */
    private String code;

    /**
     * 仓库名称
     */
    private String name;

    /**
     * 仓库状态（true:已被该用户使用 false:未被该用户使用）
     */
    private Boolean flag;

    public static WarehouseStatusDTO convertToDTO(Warehouse entity) {
        WarehouseStatusDTO dto = new WarehouseStatusDTO();
        dto.setCode(entity.getCode());
        dto.setName(entity.getName());
        dto.setFlag(false);
        return dto;
    }
}
