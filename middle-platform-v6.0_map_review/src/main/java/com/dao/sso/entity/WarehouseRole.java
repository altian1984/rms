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
 * @description: 仓库角色实体类
 * @date 2019-09-29 15:00
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class WarehouseRole extends BaseEntity implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    private String id;

    /**
     * 用户id
     */
    private String userId;

    /**
     * 仓库编码
     */
    private String warehouseCode;

    /**
     * 角色id集合
     */
    private List<String> roleIds;
}
