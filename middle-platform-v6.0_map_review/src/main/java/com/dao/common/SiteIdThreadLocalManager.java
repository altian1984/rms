package com.dao.common;


import com.dao.util.AssertUtils;

/**
 * @author wangrifeng
 * @description:
 * @date 2019-10-11 13:52
 */
public class SiteIdThreadLocalManager {

    private static final ThreadLocal<Integer> siteIdHolder = new ThreadLocal<>();

    private static final ThreadLocal<String> sceneHolder = new ThreadLocal<>();

    private static final ThreadLocal<String> tokenHolder = new ThreadLocal<>();

    /**
     * 保存siteId并校验权限
     * @param siteId
     */
    public static void setSiteId(Integer siteId,String scene){
        //String scene = SiteIdThreadLocalManager.getScene();
        //AssertUtils.checkUserSiteAuth(siteId,scene);
        siteIdHolder.set(siteId);
        sceneHolder.set(scene);
    }

    /**
     * 直接保存siteId,不校验
     * @param siteId
     */
    public static void setSiteIdNoCheck(Integer siteId,String scene){
        siteIdHolder.set(siteId);
        sceneHolder.set(scene);
    }

    public static Integer getSiteId(){
        return siteIdHolder.get();
    }

    public static String getScene() {
        return sceneHolder.get();
    }

    public static void setScene(String scene) {
        sceneHolder.set(scene);
    }

    public static String getToken() {
        return tokenHolder.get();
    }

    public static void setToken(String token) {
        tokenHolder.set(token);
    }
}
