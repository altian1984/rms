package com.dao.sso.dto.response;

import com.dao.sso.entity.AuthorityMenu;
import com.dao.sso.entity.AuthorityMenuResource;
import lombok.Data;
import org.springframework.util.CollectionUtils;

import java.util.ArrayList;
import java.util.List;

/**
 * @author zhuyc
 * @description: 权限菜单DTO类
 * @date 2019-10-08 10:00
 */
@Data
public class AuthorityMenuDTO {

    private String id;

    /**
     * app代号
     */
    private String appCode;

    /**
     * 菜单
     */
    private List<AuthorityMenuResource> permissions;

    public static AuthorityMenuDTO convertToDTO(AuthorityMenu entity) {
        AuthorityMenuDTO dto = new AuthorityMenuDTO();
        dto.setAppCode(entity.getModelCode());

        if (CollectionUtils.isEmpty(entity.getPermissions())) {
            dto.setPermissions(new ArrayList<AuthorityMenuResource>());
        } else {
            dto.setPermissions(entity.getPermissions());
        }

        return dto;
    }

    public static AuthorityMenu convertToEntity(AuthorityMenuDTO dto) {
        AuthorityMenu entity = new AuthorityMenu();
        entity.setId(dto.getId());
        entity.setModelCode(dto.getAppCode());
        entity.setPermissions(dto.getPermissions());
        return entity;
    }
}
