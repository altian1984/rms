package com.dao.sso.entity;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;

import java.io.Serializable;

/**
 * 模板用户或者mq用户的权限集合
 * 对应数据库中的 [用户角色或mq用户的权限] 集合:mq_optional_model_users
 */

@Data
@NoArgsConstructor
@AllArgsConstructor
public class MQPermissionEntity implements Serializable {

    @Id
    private String id;
    private String userId;// 关联用户的id
    private String userName;// 关联用户的名称

    private String vhost;
    private String configure;
    private String exchange;
    private String write;
    private String read;

    private String createDate;
    private String updateDate;
    private String creator;
    private String modifier;

    private String permissionType;// basic 和 topic 两种

}
