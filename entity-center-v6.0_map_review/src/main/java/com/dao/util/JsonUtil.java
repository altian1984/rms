package com.dao.util;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.PropertyNamingStrategy;

import java.io.IOException;

/**
 * 转json工具类
 *
 * @author Wallen
 * @date 2023/2/16 11:53
 */
public class JsonUtil<T> {
    private static final ObjectMapper objectMapper
            = new ObjectMapper().setPropertyNamingStrategy(PropertyNamingStrategy.SNAKE_CASE);

    /**
     * 对象转Json
     *
     * @param object
     * @param incl
     * @return
     */
    public static String transferToJson(Object object, JsonInclude.Include incl) {
        objectMapper.setSerializationInclusion(incl);
        try {
            return objectMapper.writeValueAsString(object);
        } catch (JsonProcessingException e) {
            throw new RuntimeException(e);
        }
    }

    /**
     * json转对象
     *
     * @param json
     * @param clazz
     * @param <T>
     * @return
     */
    public static <T> T transferToObject(String json, Class<T> clazz) {
        try {
            return objectMapper.readValue(json, clazz);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    /**
     * data转换成对象
     *
     * @param dataObject
     * @param clazz
     * @param <T>
     * @return
     */
    public static <T> T transferDataToObject(Object dataObject, Class<T> clazz) {
        String data = JsonUtil.transferToJson(dataObject, JsonInclude.Include.ALWAYS);
        return JsonUtil.transferToObject(data, clazz);
    }
}
