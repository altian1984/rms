package com.dao.interceptor;


import com.dao.sso.entity.User;

/**
 * @author wangrifeng
 * @description:
 * @date 2019-04-01 17:51
 */
public class UserThreadLocalManager {

    private static ThreadLocal<User> userHolder = new ThreadLocal<>();

    public static void setUser(User user) {
        userHolder.set(user);
    }

    public static User getUser() {
        return userHolder.get();
    }

    public static String getUserName() {
        User user = userHolder.get();
        if (user != null) {
            return user.getUsername();
        }
        return "system";
    }

    /**
     * 查询用户所用的语言,默认为中文
     *
     * @return
     */
    public static String getUserLanguage() {
        User user = userHolder.get();
        if (user != null) {
            return user.getLanguage();
        }
        return "zh-CN";
    }

    public static void clear(){
        userHolder.remove();
    }
}
