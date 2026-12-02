package com.dao.webhook.entity;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

@Data
public class AbstractMessage implements Serializable {
    private static final long serialVersionUID = 1L;

    /**
     * 继承的配置id
     */
    String id;

    /**
     * 名称
     */
    String name;

    /**
     * 描述
     */
    String desc;

    /**
     * 消息传送方式类型
     */
    MessageType type;

    /**
     * 创建用户名
     */
    protected String createdByUser;

    /**
     * 创建时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    protected LocalDateTime createTime = LocalDateTime.now();

    /**
     * 修改用户名
     */
    protected String updatedByUser;

    /**
     * 修改时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    protected LocalDateTime updateTime = LocalDateTime.now();

    public void setUpdateTime(LocalDateTime updateTime) {
        //todo 更改updateUser
        this.updateTime = updateTime;
    }
}
