package com.dao.util;


import java.util.UUID;

/**
 * 主键生成工具类
 * 
 * @author wangrifeng
 *
 */
public class PrimaryKeyUtil {

    public static String generateId() {
        StringBuilder sb = new StringBuilder().append(UUID.randomUUID().toString()).append("_").append(DateUtil.getNowTimeStamp());
        return sb.toString();
    }

    public static void main(String[] args) {
        System.out.println(generateId());
    }
}
