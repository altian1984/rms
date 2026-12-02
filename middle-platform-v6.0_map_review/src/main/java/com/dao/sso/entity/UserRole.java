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
 * @description: 用户角色实体类
 * @date 2019-09-25 15:00
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class UserRole extends BaseEntity implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    private String id;

    /**
     * 角色Id
     */
    private String userId;

    /**
     * 角色id集合
     */
    private List<String> roleIds;
}
