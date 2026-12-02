package com.dao.resource.entity;

import com.dao.entity.common.BaseEntity;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.stereotype.Component;

@Data
@Document("DaoResourceGroupBind")
@NoArgsConstructor
@AllArgsConstructor
@Component("ResourceGroupBind")
public class ResourceGroupBind extends BaseEntity {
    @Id
    private String id;

    private Integer siteId;

    /**
     * 绑定的类型
     */
    private String bindType;

    /**
     * 绑定的类型（名称）
     */
    private String bindTypeName;

    /**
     * 需要绑定的资源组code
     */
    private String bindCode;

    /**
     * 需要绑定的资源组name
     */
    private String bindName;

    /**
     * 被绑定的资源组code
     */
    private String resourceCode;

    /**
     * 被绑定的资源组name
     */
    private String resourceName;

    /**
     * 被绑定的资源组type
     */
    private String resourceType;

    /**
     * 被绑定的资源组type（名称）
     */
    private String resourceTypeName;
}
