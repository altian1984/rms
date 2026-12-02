package com.dao.sso.dto.request;

import lombok.Data;

/**
 * @author zhuyc
 * @description: 角色分页查询条件
 * @date 2019-09-25 10:00
 */
@Data
public class RoleRequestDTO {

    /**
     * 编码
     */
    private String code;

    /**
     * app代号
     */
    private String appCode;
}
