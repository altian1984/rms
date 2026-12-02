package com.dao.sso.dto.request;

import lombok.Data;

import java.util.List;

/**
 * @author zhuyc
 * @description: 角色授权DTO
 * @date 2019-09-25 10:00
 */
@Data
public class RoleAuthorityDTO {

    private String id;

    List<String> authorityKeys;
}
