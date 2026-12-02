package com.dao.sso.entity;

import com.dao.entity.common.BaseEntity;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;

import java.io.Serializable;
import java.util.List;

/**
 * @author zhuyc
 * @description: app权限操作实体类
 * @date 2019-09-23 15:00
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class AuthorityMenu extends BaseEntity implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    private String id;

    /**
     * model代号
     */
    private String modelCode;

    /**
     * 菜单
     */
    private List<AuthorityMenuResource> permissions;
}
