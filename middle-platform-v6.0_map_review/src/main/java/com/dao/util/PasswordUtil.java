package com.dao.util;

import java.util.Random;

/**
 * 密码生成工具类，基本满足业务（极极极极低概率重复，可以说是不可能事件）
 */
public class PasswordUtil {

    /**
     * @Title: getRandomPwd
     * @Description:获取制定长度的密码，包含大小写字母、数字和特殊字符，四种的任意三种
     * @param len
     * @return String
     * @throws
     */
    public static String getRandomPwd(int len) {
        String result = null;
        while(len > 7){
            result = makeRandomPwd(len);
            if (result.matches(".*[a-z]{1,}.*") && result.matches(".*[A-Z]{1,}.*") && result.matches(".*\\d{1,}.*") && result.matches(".*[~;<@#:>%^]{1,}.*")) {
                return result;
            }
            result = makeRandomPwd(len);
        }
        return "长度不得少于8位!";
    }

    /**
     * @Title: makeRandomPwd
     * @Description:随机密码生成
     * @param len
     * @return String
     * @throws
     */
    public static String makeRandomPwd(int len) {
        char charr[] = "abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ1234567890~;<@#:>%^".toCharArray();
        StringBuilder sb = new StringBuilder();
        Random r = new Random();
        for (int x = 0; x < len; ++x) {
            sb.append(charr[r.nextInt(charr.length)]);
        }
        return sb.toString();
    }

    /**
     * @Description:随机字符串
     * @param len
     * @return String
     * @throws
     */
    public static String makeRandomStr(int len) {
        char charr[] = "abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ1234567890".toCharArray();
        StringBuilder sb = new StringBuilder();
        Random r = new Random();
        for (int x = 0; x < len; ++x) {
            sb.append(charr[r.nextInt(charr.length)]);
        }
        return sb.toString();
    }

}
