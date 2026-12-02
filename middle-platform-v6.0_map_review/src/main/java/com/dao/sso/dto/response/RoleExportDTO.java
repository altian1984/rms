package com.dao.sso.dto.response;

import com.dao.sso.entity.AppCode;
import com.dao.sso.entity.Role;
import com.dao.util.DateUtil;
import lombok.Data;

/**
 * @author zhuyc
 * @description: 角色导出DTO类
 * @date 2019-10-08 10:00
 */
@Data
public class RoleExportDTO {

    private String id;

    /**
     * 编码
     */
    private String code;

    /**
     * 标签
     */
    private String label;

    /**
     * 描述
     */
    private String description;

    /**
     * app代号
     */
    private AppCode appCode;

    public static RoleExportDTO convertToDTO(Role entity) {
        RoleExportDTO dto = new RoleExportDTO();
        dto.setId(entity.getId());
        dto.setLabel(entity.getLabel());
        dto.setDescription(entity.getDescription());
        dto.setAppCode(entity.getAppCode());
        return dto;
    }

    public static Role convertToEntity(RoleExportDTO dto) {
        Role entity = new Role();
        entity.setId(dto.getId());
        entity.setLabel(dto.getLabel());
        entity.setDescription(dto.getDescription());
        entity.setAppCode(dto.getAppCode());
        entity.setTimestampCode(DateUtil.getNowTimeStamp());
        return entity;
    }
}
