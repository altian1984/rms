package com.dao.sso.entity;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;

/**
 * 保存mq用户信息（用户名和密码、基本权限和topic权限）的实体
 * 有 siteId 概念
 * 对应数据库中的已创建的mq用户集合:mq_user
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class MQUserEntity {

    @Id
    private String id;
    private String siteId;
    private String userName;// mq登录账户
    private String password;// mq登录密码
    private String createDate;// 创建时间
    private String updateDate;// 修改/更新 时间
    private String creator; // 创建者
    private String modifier; // 修改者
    private String tags;// mq用户的tags，创建mq用户和更新mq登录密码需要用到

}
