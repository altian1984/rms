package com.dao.common;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class ResponseDTO<T> implements Serializable {
    /**
     * 返回码
     * 0 成功
     * -1 失败
     */
    private String code;
    /**
     * 返回成功或者失败的信息
     */
    private String message;

    /**
     * 当前访问接口的id
     */
    private String traceId;

    /**
     * 接口返回数据
     */
    private T data;

    /**
     * 接口统计数据
     */
    private Summary summary;
}
