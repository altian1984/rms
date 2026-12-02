package com.dao.sso.entity;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;

import java.io.Serializable;

/**
 * 权限模板中某个mq用户角色的实体
 * 对应数据库中模板的用户角色表：mq_model_user
 * 无 siteId 概念
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class MQModelUserEntity implements Serializable {

    @Id
    private String id;
    private String modelId; // 模板id，关联模板用
    private String modelName;// 关联模板的名称
    private String userName;
    private String createDate;
    private String updateDate;
    private String creator;
    private String modifier;

}
