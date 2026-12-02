package com.dao.sso.dto.response;

import lombok.Data;

import java.util.List;

/**
 * @author zhuyc
 * @description: 用户角色DTO类
 * @date 2019-10-08 10:00
 */
@Data
public class UserRoleResponseDTO {

    /**
     * 用户id
     */
    private String userId;

    List<RoleDTO> roles;
}
