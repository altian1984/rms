package com.dao.sso.entity;

import com.dao.entity.common.BaseEntity;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;

import java.io.Serializable;

/**
 * @author zhuyc
 * @description: 仓库实体类
 * @date 2019-09-29 15:00
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class Warehouse extends BaseEntity implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    private String id;

    /**
     * 仓库编码
     */
    private String code;

    /**
     * 仓库名称
     */
    private String name;

    /**
     * 仓库描述
     */
    private String description;
}
