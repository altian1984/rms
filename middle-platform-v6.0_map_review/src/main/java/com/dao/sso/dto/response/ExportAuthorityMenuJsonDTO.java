package com.dao.sso.dto.response;

import lombok.Data;

import java.util.List;

/**
 * @author zhuyc
 * @description: 导出权限菜单DTO类
 * @date 2019-09-25 10:00
 */
@Data
public class ExportAuthorityMenuJsonDTO {

    private List<AuthorityMenuDTO> authorityMenu;

    private List<RoleExportDTO> role;
}
