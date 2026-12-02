package com.dao.util;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import lombok.Getter;

/**
 * Created by Alex Tian on 2022/09/29.
 */
public class JsonUtils {
    @Getter
    private static Gson gson = new GsonBuilder().create();

    public static <T> T fromJson(String jsonStr, Class<T> tClass) {
        return gson.fromJson(jsonStr, tClass);
    }

    public static String toJson(Object o) {
        return gson.toJson(o);
    }

}
