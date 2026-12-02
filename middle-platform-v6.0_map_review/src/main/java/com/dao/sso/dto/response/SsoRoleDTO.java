package com.dao.sso.dto.response;

import com.dao.sso.entity.Role;
import lombok.Data;

import java.util.HashSet;
import java.util.Set;

/**
 * @author zhuyc
 * @description: 角色DTO类
 * @date 2019-09-25 10:00
 */
@Data
public class SsoRoleDTO {

    private String id;

    private Set<String> authorityKeys;

    private String timestampCode;

    public static SsoRoleDTO convertToDTO(Role entity) {
        SsoRoleDTO dto = new SsoRoleDTO();
        dto.setId(entity.getId());
        dto.setAuthorityKeys(new HashSet<String>(entity.getAuthorityKeys()));
        dto.setTimestampCode(entity.getTimestampCode());
        return dto;
    }
}
