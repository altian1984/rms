package com.dao.sso.dto.request;

import lombok.Data;

import java.util.List;

/**
 * @author zhuyc
 * @description: 用户角色DTO
 * @date 2019-09-25 10:00
 */
@Data
public class UserRoleDTO {

    /**
     * 用户id
     */
    private String userId;

    /**
     * 角色列表
     */
    private List<String> roleIds;
}
