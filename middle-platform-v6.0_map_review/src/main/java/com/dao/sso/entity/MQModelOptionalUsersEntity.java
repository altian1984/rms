package com.dao.sso.entity;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;

/**
 * 模板可选用户角色实体，同时映射数据库中表的对应key
 * 对应数据库中的可选用户角色集合:mq_optional_model_users
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class MQModelOptionalUsersEntity {

    @Id
    private String id;
    private String userName;// 模板角色名（带占位符）
    private String placeholder;// 角色名中的占位符标识

}
