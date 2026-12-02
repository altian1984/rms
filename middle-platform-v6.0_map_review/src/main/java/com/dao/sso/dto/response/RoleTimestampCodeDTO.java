package com.dao.sso.dto.response;

import com.dao.sso.entity.Role;
import lombok.Data;

/**
 * @author zhuyc
 * @description: 角色时间戳DTO类
 * @date 2019-10-10 10:00
 */
@Data
public class RoleTimestampCodeDTO {

    private String roleId;

    private String code;

    public static RoleTimestampCodeDTO convertToDTO(Role entity) {
        RoleTimestampCodeDTO dto = new RoleTimestampCodeDTO();
        dto.setRoleId(entity.getId());
        dto.setCode(entity.getTimestampCode());
        return dto;
    }
}
