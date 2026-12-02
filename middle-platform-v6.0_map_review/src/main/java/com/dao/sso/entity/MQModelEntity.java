package com.dao.sso.entity;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;

import java.io.Serializable;

/**
 * 权限模板实体，同时映射数据库中表的对应key
 * 对应数据库中的权限模板集合:mq_model
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class MQModelEntity implements Serializable {

    @Id
    private String id;
    private String modelName;// 模板名称
    private String createDate;// 创建时间
    private String updateDate;// 修改/更新 时间
    private String creator;
    private String modifier;

}
