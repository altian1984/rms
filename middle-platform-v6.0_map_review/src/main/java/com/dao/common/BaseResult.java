package com.dao.common;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * @author wangrifeng
 * @description:
 * @date 2020/7/10 9:33 上午
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class BaseResult<T> implements Serializable {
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
     * 接口返回数据
     */
    private T data;
    public BaseResult(String code, String message){
        this.code = code;
        this.message = message;
    }
}
