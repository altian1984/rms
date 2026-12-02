package com.dao.util;


import com.dao.common.ResultCode;
import com.dao.common.exception.RMSException;
import com.dao.sso.entity.Site;
import com.dao.sso.entity.User;
import com.dao.interceptor.UserThreadLocalManager;
import jodd.util.StringUtil;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import java.util.Collection;
import java.util.Map;

/**
 * @author wangrifeng
 * @description: 参数检查工具类
 * @date 2019-03-21 17:20
 */
public class AssertUtils {

    private static String resultCode = ResultCode.PARAMETER_ERROR.getCode();

    private static String resultDesc;

    /**
     * 必选字段校验
     *
     * @param para 参数
     * @param desc 描述
     */
    public static void checkMandatoryFailed(Object para, String desc) {
        resultDesc = ResultCode.PARAMETER_ERROR.getDesc()
                + String.format(", %s is null", desc);
        if (!checkMandatoryFailed(para)) {
            throw new RMSException(resultCode, resultDesc);
        }
    }

    /**
     * 校验siteId
     *
     * @param siteId
     */
    public static void checkSiteIdIsValid(Integer siteId,String scene) {
        checkMandatoryFailed(siteId, "siteId");
        checkMandatoryFailed(scene, "scene");
        if (siteId <= 0) {
            throw new RMSException(ResultCode.SiteId_IS_NOT_VALID.getCode(), ResultCode.SiteId_IS_NOT_VALID.getDesc());
        }
    }

    /**
     * 校验用户site权限
     *
     * @param siteId
     */
    public static void checkUserSiteAuth(Integer siteId,String scene) {
        checkMandatoryFailed(siteId, "siteId");
        checkSiteIdIsValid(siteId,scene);
        User user = UserThreadLocalManager.getUser();
        if (CollectionUtils.isEmpty(user.getSites())) {
            throw new RMSException(ResultCode.SiteId_IS_NOT_VALID.getCode(), ResultCode.SiteId_IS_NOT_VALID.getDesc(), siteId);
        } else {
            for (Site site : user.getSites()) {
                if (siteId.equals(site.getSiteId())) {
                    if(!Constant.system_scene.equals(scene)){
                        if(site.getSystemScenes() == null || !site.getSystemScenes().contains(scene)){
                            throw new RMSException(ResultCode.SiteId_IS_NOT_SUPPORT_SCENE.getCode(), ResultCode.SiteId_IS_NOT_SUPPORT_SCENE.getDesc(), siteId);
                        }
                    }
                    return;
                }
            }
            throw new RMSException(ResultCode.SiteId_IS_NOT_VALID.getCode(), ResultCode.SiteId_IS_NOT_VALID.getDesc(), siteId);
        }
    }

    /**
     * 校验pod呼叫的面是否合法 0:A面, 1:C面, 2:B面, 3:D面
     */
    public static void checkPodDirectionIsValid(Integer podDirection, String desc) {
        resultDesc = ResultCode.PARAMETER_ERROR.getDesc()
                + String.format(", %s is not valid", desc);
        boolean isValid = podDirection != 0 && podDirection != 1 && podDirection != 2 && podDirection != 3;
        if (isValid) {
            throw new RMSException(resultCode, resultDesc);
        }
    }

    /**
     * 校验type是否合法 1:代表在线任务列表,0:代表历史任务
     */
    public static void checkPodTypeIsValid(String type) {
        boolean isValid = StringUtils.isEmpty(type) || !type.equals("0") && !type.equals("1");
        if (isValid) {
            throw new RMSException(ResultCode.TYPE_IS_NOT_VALID.getCode(), ResultCode.TYPE_IS_NOT_VALID.getDesc());
        }
    }

    /**
     * 必选字段校验
     *
     * @param para 参数
     * @return boolean true为非空
     */
    public static boolean checkMandatoryFailed(Object para) {
        if (para instanceof Collection && null != para) {
            if (((Collection) para).isEmpty()) {
                return false;
            } else {
                return true;
            }

        }
        if (para instanceof Map && null != para) {
            if (((Map) para).isEmpty()) {
                return false;
            } else {
                return true;
            }
        }
        if (para instanceof String) {
            if (StringUtil.isNotBlank(String.valueOf(para))) {
                return true;
            } else {
                return false;
            }
        }
        if (null != para) {
            return true;
        }
        return false;
    }


}
