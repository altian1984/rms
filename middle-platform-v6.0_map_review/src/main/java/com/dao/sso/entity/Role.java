package com.dao.sso.entity;

import com.dao.entity.common.BaseEntity;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;

import java.io.Serializable;
import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class Role extends BaseEntity implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    private String id;

    /**
     * 名称
     */
    private String label;

    /**
     * 描述
     */
    private String description;

    /**
     * app代号
     */
    private AppCode appCode;

    /**
     * 授权的菜单key
     */
    private List<String> authorityKeys;

    /**
     * 时间戳
     */
    private String timestampCode;

    private Integer level;
}
