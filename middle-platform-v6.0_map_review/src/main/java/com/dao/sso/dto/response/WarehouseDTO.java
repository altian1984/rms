package com.dao.sso.dto.response;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.dao.sso.entity.Warehouse;
import com.dao.util.DateUtil;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * @author zhuyc
 * @description: 仓库DTO类
 * @date 2019-09-27 15:00
 */
@Data
public class WarehouseDTO {

    private String id;

    /**
     * 仓库编码
     */
    private String code;

    /**
     * 仓库名称
     */
    private String name;

    /**
     * 仓库描述
     */
    private String description;

    /**
     * 创建时间
     */
    @JsonFormat(pattern = DateUtil.NORMAL_DATE_TIME_PATTERN)
    private LocalDateTime createTime;

    /**
     * 修改时间
     */
    @JsonFormat(pattern = DateUtil.NORMAL_DATE_TIME_PATTERN)
    private LocalDateTime updateTime;

    public static WarehouseDTO convertToDTO(Warehouse entity) {
        WarehouseDTO dto = new WarehouseDTO();
        dto.setId(entity.getId());
        dto.setCode(entity.getCode());
        dto.setName(entity.getName());
        dto.setDescription(entity.getDescription());
        dto.setCreateTime(entity.getCreateTime());
        dto.setUpdateTime(entity.getUpdateTime());
        return dto;
    }
}
