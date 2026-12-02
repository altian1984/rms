package com.dao.interceptor;


import com.auth0.jwt.JWT;
import com.auth0.jwt.JWTVerifier;
import com.auth0.jwt.algorithms.Algorithm;
import com.auth0.jwt.exceptions.JWTDecodeException;
import com.auth0.jwt.exceptions.JWTVerificationException;
import com.dao.certificate.CertificateInfo;
import com.dao.certificate.dto.LimitValidationDTO;
import com.dao.certificate.entity.Verification;
import com.dao.certificate.service.SystemInfoService;
import com.dao.common.ResultCode;
import com.dao.common.SiteIdThreadLocalManager;
import com.dao.common.exception.SsoException;
import com.dao.common.log.RMSLogService;
import com.dao.dto.base.ResultDTO;
import com.dao.memory.CommonSiteMemoryManager;
import com.dao.sso.constant.MessageConstant;
import com.dao.sso.constant.StatusConstant;
import com.dao.sso.entity.Site;
import com.dao.sso.entity.User;
import com.dao.sso.entity.UserSite;
import com.dao.sso.entity.UserType;
import com.dao.sso.service.SiteService;
import com.dao.sso.service.UserSiteService;
import com.dao.sso.service.UserService;
import com.dao.translate.I18nService;
import com.dao.util.PropertyUtil;
import com.dao.util.Util;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections.CollectionUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.env.Environment;
import org.springframework.util.StringUtils;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.ModelAndView;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.io.PrintWriter;
import java.lang.reflect.Method;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.*;


/**
 * @author wangrifeng
 * @date 2019-01-20 20:41
 */
@Slf4j
public class AuthenticationInterceptor implements HandlerInterceptor {

    private RMSLogService rmsLogService;

    @Autowired
    void initLog( RMSLogService rmsLogService){
        rmsLogService.setLog(log);
        this.rmsLogService = rmsLogService;
    }

    @Autowired
    private UserService userService;

    @Autowired
    private SystemInfoService systemInfoService;

    @Autowired
    private Environment env;

    @Autowired
    private UserSiteService userSiteService;

    @Autowired
    private SiteService siteService;

    @Autowired
    private CommonSiteMemoryManager commonSiteMemoryManager;

    @Autowired
    private I18nService i18nService;

    @Override
    public boolean preHandle(HttpServletRequest httpServletRequest, HttpServletResponse httpServletResponse, Object object) throws Exception {
        //抢锁判断
        if(!commonSiteMemoryManager.isSystemLock()){
            throw new SsoException("-1", "验证失败,当前服务无法访问!");
        }
        //log.debug("开始验证token权限====================================");
        //实现跨域
        crossDomain(httpServletRequest, httpServletResponse);

        // 从 http 请求头Authorization中取出 token
        String token = httpServletRequest.getHeader("Authorization");
        if (token != null) {
            token = token.replaceFirst("Bearer", "").trim();
        } else {
            //TODO 删除token
            token = httpServletRequest.getHeader("token");
        }

        String sign = httpServletRequest.getParameter("sign");

        httpServletResponse.addHeader("SSO-URL", env.getProperty("sso.api.endpoint"));
        //时区
        httpServletResponse.addHeader("TIME-ZONE", getTimeZoneMinute());

        //获取siteId
        String siteId = httpServletRequest.getHeader("siteId");
        String scene = httpServletRequest.getHeader("scene");

        if (StringUtils.isEmpty(siteId)){
            siteId = httpServletRequest.getParameter("siteId");
        }

        // 如果不是映射到方法直接通过
        if (!(object instanceof HandlerMethod)) {
            return true;
        }

        //使用公用的token也直接通过
//        if (PropertyKey.COMMON_TOKEN.equals(token)){
//            if (!StringUtils.isEmpty(siteId)) {
//                siteIdThreadLocalManager.setSiteIdNoCheck(Integer.valueOf(siteId));
//            }
//            return true;
//        }
        if (token == null){
            token = httpServletRequest.getParameter("token");
        }



        if(!StringUtils.isEmpty(siteId) && !"null".equals(siteId)){
            SiteIdThreadLocalManager.setSiteIdNoCheck(Integer.parseInt(siteId),scene);
        }else {
            siteId = null;
            SiteIdThreadLocalManager.setSiteId(null,null);
        }

        HandlerMethod handlerMethod = (HandlerMethod) object;
        Method method = handlerMethod.getMethod();
        //检查是否有passToken注释，有则跳过认证
        if (method.isAnnotationPresent(PassToken.class)) {
            PassToken passToken = method.getAnnotation(PassToken.class);
            if (passToken.required()) {
                if (!StringUtils.isEmpty(siteId)) {
                    //log.debug("用户登录，跳过验证====================================");
                    SiteIdThreadLocalManager.setSiteIdNoCheck(Integer.valueOf(siteId),scene);
                }
                if(token != null){
                    String userId = null;
                    try {
                        userId = JWT.decode(token).getAudience().get(0);
                    } catch (JWTDecodeException j) {
                        rmsLogService.info(SiteIdThreadLocalManager.getSiteId(),"token解析userId失败");
                    }
                    if(null != userId){
                        User user = userService.findUserById(userId);
                        if(user != null){
                            UserThreadLocalManager.setUser(user);
                        }
                    }
                }
                return true;
            }
        }

        String userId;
        try {
            userId = JWT.decode(token).getAudience().get(0);
        } catch (JWTDecodeException j) {
            rmsLogService.info(SiteIdThreadLocalManager.getSiteId(),"token解析userId失败");
            throw new SsoException(StatusConstant.FAILED, PropertyUtil.getMessage(MessageConstant.VALIDATION_FAIL));
        }

        User user = userService.findUserById(userId);

//        if ("sso-123".equals(sign)) {
//            token = httpServletRequest.getParameter("token");
//        }
        String key = "platform.certificate.";
        Verification verification = commonSiteMemoryManager.getVerification();
        CertificateInfo systemInfoDTO = null;
        if(verification != null){
            systemInfoDTO = verification.getSystemInfoDTO();
        }
        if(systemInfoDTO == null){
            ResultDTO resultDTO = new ResultDTO();
            resultDTO.setCode(StatusConstant.NO_CERTIFICATE);
            resultDTO.setMessage(i18nService.getValueFromI18n(key + MessageConstant.NO_CERTIFICATE));
            returnJson(httpServletResponse, Util.GSON.toJson(resultDTO));
            return false;
        }

        if(!CollectionUtils.isEmpty(systemInfoDTO.getSystemAuths())){
            LimitValidationDTO message = null;
            try {
                //判断证书生效时间
                message = systemInfoService.checkUrls(httpServletRequest.getHeader("scene"),httpServletRequest.getRequestURI(),systemInfoDTO);
            }catch (Exception exception){
                rmsLogService.warn(null,"证书生效时间判断异常，[{}]", Util.getExceptionInfo(exception));
            }
            if (message != null && !message.isValid()){
                rmsLogService.info(SiteIdThreadLocalManager.getSiteId(),"token解析userId失败");
                throw new SsoException(StatusConstant.CERTIFICATE_NO_URL, message.getMessage());
            }
        }

        if (systemInfoDTO.getEffectDay() != null){
            LimitValidationDTO message = null;
            try {
                //判断证书生效时间
                message = systemInfoService.checkEffectDay(systemInfoDTO);
            }catch (Exception exception){
                rmsLogService.warn(null,"证书生效时间判断异常，[{}]", Util.getExceptionInfo(exception));
            }
            if (message != null && !message.isValid()){
                rmsLogService.info(SiteIdThreadLocalManager.getSiteId(),"token解析userId失败");
                throw new SsoException(StatusConstant.CERTIFICATE_NO_EFFECT, message.getMessage());
            }
        }

        try{
            LimitValidationDTO message = systemInfoService.checkRegions();
            if(message != null && !message.isValid()){
                throw new SsoException(StatusConstant.CERTIFICATE_REGION_ERROR, message.getMessage());
            }
        }catch (Exception e){
            rmsLogService.warn(null,"证书生效时间判断异常，[{}]", Util.getExceptionInfo(e));
        }


        // 执行认证
        if (StringUtils.isEmpty(token)) {
            rmsLogService.info(SiteIdThreadLocalManager.getSiteId(),"token为null，验证失败");
            throw new SsoException(StatusConstant.FAILED, PropertyUtil.getMessage(MessageConstant.NO_TOKEN));
        }
        SiteIdThreadLocalManager.setToken(token);

        // 获取 token 中的 user id


        if(systemInfoDTO.getIsDeveloper() == null || !systemInfoDTO.getIsDeveloper()){//不是系统开发者，进判断
            String methodName = method.getName();
            if (!verification.getStatus()){
                if (!methodName.contains("getAlertCenterCount")){
                    Boolean canNetWork = systemInfoService.canNetworking.get(userId);
                    if (canNetWork == null || canNetWork){ //没访问过或者能访问外网
                        String startUpCode = systemInfoService.getStartUpCode(verification, systemInfoDTO, userId);
                        if (StringUtils.isEmpty(startUpCode)){ //验证码是空的
                            ResultDTO resultDTO = new ResultDTO();
                            resultDTO.setCode(StatusConstant.GET_STARTUPCODE);
                            resultDTO.setMessage(i18nService.getValueFromI18n(key + MessageConstant.GET_STARTUPCODE));
                            returnJson(httpServletResponse, Util.GSON.toJson(resultDTO));
                            return false;
                        }
                    }
                }
            }
        }

        if (user == null) {
            rmsLogService.info(SiteIdThreadLocalManager.getSiteId(),"user不存在，验证失败");
            throw new SsoException(StatusConstant.FAILED, PropertyUtil.getMessage(MessageConstant.LOGIN_USER_EXIST));
        }
            if (!user.getUsername().equals("admin")){
                if(user != null){
                    LimitValidationDTO message = null;
                    try {
                        CertificateInfo systemInfo = commonSiteMemoryManager.getSystemInfoDTO();
                        //SystemInfoDTO systemInfoDTO = systemInfoService.getSystemInfoDTO();
                        message = systemInfoService.checkExpiryTime(systemInfo);
                    } catch (Exception e) {
                        e.printStackTrace();
                    }
                    if(message != null && !message.isValid()){
                        rmsLogService.warn(siteId==null?null:new Integer(siteId),"授权证书失效!");
                        throw new SsoException(StatusConstant.FAILED, message.getMessage());
                    }
                }
            }

        if (user.getDisable() != null && user.getDisable()) {
            rmsLogService.info(SiteIdThreadLocalManager.getSiteId(),"user已被禁用，验证失败");
            throw new SsoException(StatusConstant.FAILED, PropertyUtil.getMessage(MessageConstant.USER_IS_DISABLE));
        }

        long time = System.currentTimeMillis();
        if (user.getExpireDate() != null && user.getExpireDate() < time){
            rmsLogService.info(SiteIdThreadLocalManager.getSiteId(),"用户[{}]已过期!",user.getUsername());
            throw new SsoException(StatusConstant.FAILED, PropertyUtil.getMessage(MessageConstant.USER_IS_EXPIRE));
        }
//        if (!token.equals(user.getToken())) {
//            rmsLogService.info(siteIdThreadLocalManager.getSiteId(),"token验证失败");
//            throw new SsoException(StatusConstant.FAILED, PropertyUtil.getMessage(MessageConstant.VALIDATION_FAIL));
//        }
        if (JWT.decode(token).getAudience().size() != 1){
            String appId = JWT.decode(token).getAudience().get(1);
            if (StringUtils.isEmpty(appId)){
                appId = "default";
            }
            if (UserType.USER.equals(user.getUserType())){
                if (!token.equals(user.getAppTokenMap().get(appId))){
                    rmsLogService.info(SiteIdThreadLocalManager.getSiteId(),"user类型用户token验证失败");
                    throw new SsoException(StatusConstant.FAILED, PropertyUtil.getMessage(MessageConstant.VALIDATION_FAIL));
                }
            }else if (UserType.APP.equals(user.getUserType())){
                if (!token.equals(user.getToken())){
                    rmsLogService.info(SiteIdThreadLocalManager.getSiteId(),"app类型用户token验证失败");
                    throw new SsoException(StatusConstant.FAILED, PropertyUtil.getMessage(MessageConstant.VALIDATION_FAIL));
                }
            }

        }else{
            if (!token.equals(user.getToken())){
                rmsLogService.info(SiteIdThreadLocalManager.getSiteId(),"token验证失败");
                throw new SsoException(StatusConstant.FAILED, PropertyUtil.getMessage(MessageConstant.VALIDATION_FAIL));
            }
        }

        // 验证 token
        JWTVerifier jwtVerifier = JWT.require(Algorithm.HMAC256(user.getPassword())).build();
        try {
            jwtVerifier.verify(token);
        } catch (JWTVerificationException e) {
            rmsLogService.info(SiteIdThreadLocalManager.getSiteId(),"校验token失败");
            throw new SsoException(StatusConstant.FAILED, PropertyUtil.getMessage(MessageConstant.VALIDATION_FAIL));
        }
        List<Site> sites = new ArrayList<>();
        List<UserSite> userSites = userSiteService.getUserSiteByUserId(user.getId());
        Site currentSite = null;
        if (!CollectionUtils.isEmpty(userSites)) {
            for (UserSite userSite : userSites) {
                Site site = siteService.querySiteBySiteId(userSite.getSiteId());
                sites.add(site);
                if(!StringUtils.isEmpty(siteId) && site.getSiteId() == Integer.parseInt(siteId)){
                    currentSite = site;
                }
            }
        }
        if(currentSite != null && currentSite.getExpireDate() != null && currentSite.getExpireDate() < time){
            rmsLogService.info(SiteIdThreadLocalManager.getSiteId(),"site已过期");
            throw new SsoException(StatusConstant.FAILED, PropertyUtil.getMessage(MessageConstant.site_IS_EXPIRE));
        }
        user.setSites(sites);
//        if(siteId != null){
//            rmsLogService.debug(Integer.parseInt(siteId),"用户[{}]访问{}",user.getUsername(),httpServletRequest.getRequestURI());
//        }
        //rmsLogService.debug(null,"用户[{}]访问{}",user.getUsername(),httpServletRequest.getRequestURI());
        UserThreadLocalManager.setUser(user);
        new PropertyUtil(user.getLanguage());
        //log.debug("验证token成功====================================");

        if (!StringUtils.isEmpty(siteId)){
            SiteIdThreadLocalManager.setSiteId(Integer.valueOf(siteId),scene);
        }
        return true;
    }

    private void returnJson(HttpServletResponse response, String result) throws Exception {
        PrintWriter writer = null;
        response.setCharacterEncoding("UTF-8");
        response.setContentType("application/json; charset=utf-8"); // 建议改为json
        try {
            writer = response.getWriter();
            writer.print(result);
            writer.flush(); // 确保内容写入
        } catch (IOException e) {
            rmsLogService.error(null,"写入response失败!",e);
        } finally {
            if (writer != null) {
                writer.close();
            }
        }
    }

    @Override
    public void postHandle(HttpServletRequest httpServletRequest, HttpServletResponse httpServletResponse, Object o, ModelAndView modelAndView) throws Exception {
    }

    @Override
    public void afterCompletion(HttpServletRequest httpServletRequest, HttpServletResponse httpServletResponse, Object o, Exception e) throws Exception {
        UserThreadLocalManager.clear();
    }

    public void crossDomain(HttpServletRequest request, HttpServletResponse response) {
        response.setHeader("Access-Control-Allow-Origin", "*");
        response.setHeader("Access-Control-Allow-Methods", "PUT,POST,GET,DELETE,OPTIONS,PATCH");
        response.setHeader("Access-Control-Allow-Headers",
                "Origin, X-Requested-With, Content-Type, Accept, Authorization, token, Content-Disposition, fileName, SSO-URL, TIME-ZONE, siteId, appId, scene");
        response.setHeader("Access-Control-Expose-Headers","fileName, SSO-URL, TIME-ZONE, Content-disposition");
    }

    public String getTimeZoneMinute() {
        Calendar cal = Calendar.getInstance();
        return cal.getTimeZone().getID();
    }


}
