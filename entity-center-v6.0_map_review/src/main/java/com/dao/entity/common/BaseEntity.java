package com.dao.entity.common;

import com.dao.common.Program;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * @author wangrifeng
 * @description:
 * @date 2019-08-02 17:16
 */
@Data
public class BaseEntity implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 创建用户名
     */
    @Program(code = "createdByUser",name = "createdByUser",desc = "创建用户名")
    protected String createdByUser;

    /**
     * 创建时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @Program(code = "createTime",name = "createTime",desc = "创建时间")
    protected LocalDateTime createTime = LocalDateTime.now();

    /**
     * 修改用户名
     */
    @Program(code = "updatedByUser",name = "updatedByUser",desc = "修改用户名")
    protected String updatedByUser;

    /**
     * 修改时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @Program(code = "updateTime",name = "updateTime",desc = "修改时间")
    protected LocalDateTime updateTime = LocalDateTime.now();

    public void setUpdateTime(LocalDateTime updateTime) {
        //todo 更改updateUser
        this.updateTime = updateTime;
    }
}
