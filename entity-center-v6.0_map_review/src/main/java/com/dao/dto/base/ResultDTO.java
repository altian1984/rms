package com.dao.dto.base;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 消息响应
 *
 * @author wangrifeng
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class ResultDTO<T> {

    /**
     * -1失败 ，0-成功
     */
    private String code;

    private String message;

    private T data;

    public void setCodeAndMessage(String code, String message) {
        this.code = code;
        this.message = message;
    }

    public ResultDTO(String code, String message) {
        this.code = code;
        this.message = message;
        this.data = null;
    }

    public static <T> ResultDTO<T> success(T t) {
        ResultDTO<T> resultDTO = new ResultDTO<>();
        resultDTO.setCode("0");
        resultDTO.setMessage("success");
        resultDTO.setData(t);
        return resultDTO;
    }

    public static <T> ResultDTO<T> success () {
        ResultDTO<T> resultDTO = new ResultDTO<>();
        resultDTO.setCode("0");
        resultDTO.setMessage("success");
        return resultDTO;
    }

    public static <T> ResultDTO<T> fail () {
        ResultDTO<T> resultDTO = new ResultDTO<>();
        resultDTO.setCode("-1");
        resultDTO.setMessage("fail");
        return resultDTO;
    }
//    public ResultDTO<T> fail (String message) {
//        ResultDTO<T> resultDTO = new ResultDTO<>();
//        resultDTO.setCode("-1");
//        resultDTO.setMessage(message);
//        return resultDTO;
//    }
//
    public static <T> ResultDTO<T> fail(String message) {
        ResultDTO<T> resultDTO = new ResultDTO<>();
        resultDTO.setMessage(message);
        resultDTO.setCode("-1");
        return resultDTO;
    }
}
