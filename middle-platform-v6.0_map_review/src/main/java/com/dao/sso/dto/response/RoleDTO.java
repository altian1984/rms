package com.dao.sso.dto.response;

import com.dao.sso.entity.Role;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/**
 * @author zhuyc
 * @description: 角色DTO类
 * @date 2019-09-25 10:00
 */
@Data
public class RoleDTO {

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
     * 创建时间
     */
    private LocalDateTime createDate;

    /**
     * 修改时间
     */
    private LocalDateTime updateDate;

    private Integer level;

    private List<String> authorityKeys;

    public static RoleDTO convertToDTO(Role entity) {
        RoleDTO dto = new RoleDTO();
        dto.setId(entity.getId());
        dto.setLabel(entity.getLabel());
        dto.setDescription(entity.getDescription());
        dto.setCreateDate(entity.getCreateTime());
        dto.setUpdateDate(entity.getUpdateTime());
        dto.setLevel(entity.getLevel());
        dto.setAuthorityKeys(entity.getAuthorityKeys());
        return dto;
    }
}
