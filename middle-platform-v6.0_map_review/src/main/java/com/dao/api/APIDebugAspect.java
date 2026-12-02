package com.dao.api;

import com.dao.common.SiteIdThreadLocalManager;
import com.dao.common.TrackIdManager;
import com.dao.common.log.RMSLogService;

import com.dao.interceptor.PassLog;
import com.dao.interceptor.UserThreadLocalManager;
import com.dao.sso.entity.Log;
import com.dao.sso.entity.User;
import com.dao.sso.service.LogService;
import com.dao.util.Util;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.annotation.AfterReturning;
import org.aspectj.lang.annotation.AfterThrowing;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Before;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import javax.servlet.DispatcherType;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.lang.reflect.Method;
import java.util.Date;
import java.util.Map;
import java.util.Objects;
import com.dao.util.NullSafeConcurrentMap;
import java.util.stream.Stream;

@Aspect
@Component
@Slf4j
@Order(10)
public class APIDebugAspect {


    private RMSLogService rmsLogService;

    @Autowired
    private LogService logService;

    private Map<String,Long> logMap = new NullSafeConcurrentMap<>();

    @Autowired
    void initLog(RMSLogService rmsLogService) {
        rmsLogService.setLog(log);
        this.rmsLogService = rmsLogService;
    }


    @Before("@annotation(org.springframework.web.bind.annotation.RequestMapping)")
    public void aroundAdviceRequest(JoinPoint joinPoint) throws Throwable {
        TrackIdManager.reset();
        MethodSignature signature = (MethodSignature) joinPoint.getSignature();
        Long count = Stream.of(signature.getMethod().getDeclaredAnnotations())
                .filter(annotation -> annotation.annotationType() == RequestMapping.class)
                .count();
        if (count >= 1) {
            RequestMethod[] methods = signature.getMethod().getAnnotation(RequestMapping.class).method();
            if (methods != null && methods.length > 0) {
                boolean flag = true;
                for(RequestMethod method : methods){
                    if("get".equals(method.name()) || "GET".equals(method.name())){
                        flag = false;
                        break;
                    }
                }
                if(flag){
                    Integer siteId = SiteIdThreadLocalManager.getSiteId();
                    String[] values = signature.getMethod().getAnnotation(RequestMapping.class).value();
                    rmsLogService.apiDebug(siteId, String.format("path:%s | %s", values[0], getMethodInfo(joinPoint)));
                }

            }
        }
        logMap.put(TrackIdManager.getTrackId(), System.currentTimeMillis());
    }

    @AfterReturning(value = "@annotation(org.springframework.web.bind.annotation.RequestMapping)",returning = "retVal")
    public  void afterRequest(JoinPoint joinPoint, Object retVal) throws Exception {

        saveLog("success",retVal,joinPoint,"request");

    }

    @AfterThrowing(value="@annotation(org.springframework.web.bind.annotation.RequestMapping)",throwing = "ex")
    public void afterThrowingRequest(JoinPoint joinPoint, Throwable ex) throws Exception {


        saveLog("error",ex.getMessage(),joinPoint,"request");
    }


    @Before("@annotation(org.springframework.web.bind.annotation.GetMapping)")
    public void aroundAdviceGetMapping(JoinPoint joinPoint) throws Throwable {
        TrackIdManager.reset();
        MethodSignature signature = (MethodSignature) joinPoint.getSignature();
        Long count = Stream.of(signature.getMethod().getDeclaredAnnotations())
                .filter(annotation -> annotation.annotationType() == GetMapping.class)
                .count();
        if (count >= 1) {
            String[] values = signature.getMethod().getAnnotation(GetMapping.class).value();
            if (values != null && values.length > 0) {
                rmsLogService.apiDebug(null, String.format("path:%s | %s", values[0], getMethodInfo(joinPoint)));
            }
        }
        logMap.put(TrackIdManager.getTrackId(), System.currentTimeMillis());

    }

    /**
     * 后置通知 用户执行完后记录日志
     * @param joinPoint 切点
     */
    @AfterReturning(value = "@annotation(org.springframework.web.bind.annotation.GetMapping)",returning = "retVal")
    public  void afterGet(JoinPoint joinPoint, Object retVal) throws Exception {

        saveLog("success",retVal,joinPoint,"get");

    }

    @AfterThrowing(value="@annotation(org.springframework.web.bind.annotation.GetMapping)",throwing = "ex")
    public void afterThrowingGet(JoinPoint joinPoint, Throwable ex) throws Exception {


        saveLog("error",ex.getMessage(),joinPoint,"get");
    }

    @Before("@annotation(org.springframework.web.bind.annotation.DeleteMapping)")
    public void aroundAdviceDeleteMapping(JoinPoint joinPoint) throws Throwable {
        TrackIdManager.reset();
        MethodSignature signature = (MethodSignature) joinPoint.getSignature();
        Long count = Stream.of(signature.getMethod().getDeclaredAnnotations())
                .filter(annotation -> annotation.annotationType() == DeleteMapping.class)
                .count();
        if (count >= 1) {
            String[] values = signature.getMethod().getAnnotation(DeleteMapping.class).value();
            if (values != null && values.length > 0) {
                Integer siteId = SiteIdThreadLocalManager.getSiteId();
                rmsLogService.apiDebug(siteId, String.format("path:%s | %s", values[0], getMethodInfo(joinPoint)));
            }
        }
        logMap.put(TrackIdManager.getTrackId(), System.currentTimeMillis());
    }

    /**
     * 后置通知 用户执行完后记录日志
     * @param joinPoint 切点
     */
    @AfterReturning(value = "@annotation(org.springframework.web.bind.annotation.DeleteMapping)",returning = "retVal")
    public  void afterDelete(JoinPoint joinPoint, Object retVal) throws Exception {

        saveLog("success",retVal,joinPoint,"delete");

    }

    @AfterThrowing(value="@annotation(org.springframework.web.bind.annotation.DeleteMapping)",throwing = "ex")
    public void afterThrowingDelete(JoinPoint joinPoint, Throwable ex) throws Exception {


        saveLog("error",ex.getMessage(),joinPoint,"delete");
    }


    @Before("@annotation(org.springframework.web.bind.annotation.PostMapping)")
    public void aroundAdvicePostMapping(JoinPoint joinPoint) throws Throwable {
        TrackIdManager.reset();
        MethodSignature signature = (MethodSignature) joinPoint.getSignature();
        Long count = Stream.of(signature.getMethod().getDeclaredAnnotations())
                .filter(annotation -> annotation.annotationType() == PostMapping.class)
                .count();
        if (count >= 1) {
            String[] values = signature.getMethod().getAnnotation(PostMapping.class).value();
            if (values != null && values.length > 0) {
                Integer siteId = SiteIdThreadLocalManager.getSiteId();
                rmsLogService.apiDebug(siteId, String.format("path:%s | %s", values[0], getMethodInfo(joinPoint)));
            }
        }
        logMap.put(TrackIdManager.getTrackId(), System.currentTimeMillis());
    }

    /**
     * 后置通知 用户执行完后记录日志
     * @param joinPoint 切点
     */
    @AfterReturning(value = "@annotation(org.springframework.web.bind.annotation.PostMapping)",returning = "retVal")
    public  void afterPost(JoinPoint joinPoint, Object retVal) throws Exception {

        saveLog("success",retVal,joinPoint,"post");

    }

    @AfterThrowing(value="@annotation(org.springframework.web.bind.annotation.PostMapping)",throwing = "ex")
    public void afterThrowingPost(JoinPoint joinPoint, Throwable ex) throws Exception {


        saveLog("error",ex.getMessage(),joinPoint,"post");
    }

    @Before("@annotation(org.springframework.web.bind.annotation.PutMapping)")
    public void aroundAdvicePutMapping(JoinPoint joinPoint) throws Throwable {
        TrackIdManager.reset();
        MethodSignature signature = (MethodSignature) joinPoint.getSignature();
        Long count = Stream.of(signature.getMethod().getDeclaredAnnotations())
                .filter(annotation -> annotation.annotationType() == PutMapping.class)
                .count();
        if (count >= 1) {
            String[] values = signature.getMethod().getAnnotation(PutMapping.class).value();
            if (values != null && values.length > 0) {
                Integer siteId = SiteIdThreadLocalManager.getSiteId();
                rmsLogService.apiDebug(siteId, String.format("path:%s | %s", values[0], getMethodInfo(joinPoint)));
            }
        }
        logMap.put(TrackIdManager.getTrackId(), System.currentTimeMillis());
    }

    /**
     * 后置通知 用户执行完后记录日志
     * @param joinPoint 切点
     */
    @AfterReturning(value = "@annotation(org.springframework.web.bind.annotation.PutMapping)",returning = "retVal")
    public  void afterPut(JoinPoint joinPoint, Object retVal) throws Exception {

        saveLog("success",retVal,joinPoint,"put");

    }

    @AfterThrowing(value="@annotation(org.springframework.web.bind.annotation.PutMapping)",throwing = "ex")
    public void afterThrowingPut(JoinPoint joinPoint, Throwable ex) throws Exception {


        saveLog("error",ex.getMessage(),joinPoint,"put");
    }

    @Before("@annotation(org.springframework.web.bind.annotation.PatchMapping)")
    public void aroundAdvicePatchMapping(JoinPoint joinPoint) throws Throwable {
        MethodSignature signature = (MethodSignature) joinPoint.getSignature();
        Long count = Stream.of(signature.getMethod().getDeclaredAnnotations())
                .filter(annotation -> annotation.annotationType() == PatchMapping.class)
                .count();
        if (count >= 1) {
            String[] values = signature.getMethod().getAnnotation(PatchMapping.class).value();
            if (values != null && values.length > 0) {
                Integer siteId = SiteIdThreadLocalManager.getSiteId();
                rmsLogService.apiDebug(siteId, String.format("path:%s | %s", values[0], getMethodInfo(joinPoint)));
            }
        }
        logMap.put(TrackIdManager.getTrackId(), System.currentTimeMillis());
    }

    /**
     * 后置通知 用户执行完后记录日志
     * @param joinPoint 切点
     */
    @AfterReturning(value = "@annotation(org.springframework.web.bind.annotation.PatchMapping)",returning = "retVal")
    public  void afterPatch(JoinPoint joinPoint, Object retVal) throws Exception {

        saveLog("success",retVal,joinPoint,"patch");

    }

    @AfterThrowing(value="@annotation(org.springframework.web.bind.annotation.PatchMapping)",throwing = "ex")
    public void afterThrowingPatch(JoinPoint joinPoint, Throwable ex) throws Exception {


        saveLog("error",ex.getMessage(),joinPoint,"patch");
    }

    private String getMethodInfo(JoinPoint point) {
        String userName = UserThreadLocalManager.getUserName();
        String className = point.getSignature().getDeclaringType().getSimpleName();
        String methodName = point.getSignature().getName();
        String[] parameterNames = ((MethodSignature) point.getSignature()).getParameterNames();
        StringBuilder sb = null;
        if (Objects.nonNull(parameterNames)) {
            sb = new StringBuilder();
            for (int i = 0; i < parameterNames.length; i++) {
                String value = point.getArgs()[i] != null ? point.getArgs()[i].toString() : "null";
                sb.append(parameterNames[i] + ":" + value + "; ");
            }
        }
        sb = sb == null ? new StringBuilder() : sb;
        String info = String.format("user:%s | class:%s | method:%s | args:%s", userName, className, methodName, sb.toString());
        return info;
    }


    private void saveLog(String status, Object message,JoinPoint joinPoint,String type) throws Exception{
        //生成log实体类

        rmsLogService.trace(null, "保存访问记录,trackId[{}]", TrackIdManager.getTrackId());
        long time = System.currentTimeMillis();
        long beforeTime = logMap.get(TrackIdManager.getTrackId());
        //获取当前用户
        HttpServletRequest request =
                ((ServletRequestAttributes) Objects.requireNonNull(RequestContextHolder.getRequestAttributes()))
                        .getRequest();
        //HttpSession httpSession = request.getSession();
        boolean flag = skipSave(joinPoint);
        if(flag){
            logMap.remove(TrackIdManager.getTrackId());
            return;
        }
        if(request.getRequestURI().contains("/dao/") && !request.getRequestURI().contains("apiLog") && !request.getDispatcherType().equals(DispatcherType.ERROR)){
            User currentUser = UserThreadLocalManager.getUser();

            if(!request.getMethod().equals("GET")){
                String[] opertion = getServiceMthodDescription(joinPoint,message,type);
                try {
                    Log log = new Log();
                    Date date = new Date();
                    log.setUpdatetime(new Date());
                    log.setStatus(status);
//            log.setModule(LogModuleEnum.COORDINATOR.getCode());
                    log.setOperation(opertion[1]);
                    log.setIp(request.getRemoteAddr());
                    log.setUrl(request.getRequestURI());
                    log.setType(request.getMethod());
                    log.setBrower(request.getHeader("User-agent"));
                    log.setDeleted(0);
                    if(joinPoint.getArgs() != null){
                        for(Object o : joinPoint.getArgs()){
                            if(o instanceof HttpServletRequest || o instanceof HttpServletResponse){

                            }else{
                                if(o != null && o.toString().length() <= 10000000){
                                    log.setZipRequest(Util.GSON.toJson(o));
                                    break;
                                }
                            }
                        }
                    }
                    log.setUsername(currentUser == null? null:currentUser.getUsername());
                    log.setZipResponse(opertion[2]);
                    log.setTime(time-beforeTime);
                    log.setTrackId(TrackIdManager.getTrackId());
                    log.setSiteId(SiteIdThreadLocalManager.getSiteId());
                    logService.saveOrUpdateLog(log);
                }catch (Exception e){
                    rmsLogService.error(null,"保存接口日志error:{}",Util.getExceptionInfo(e));
                }
            }
        }
        logMap.remove(TrackIdManager.getTrackId());
    }

    private boolean skipSave(JoinPoint joinPoint) throws Exception{
        boolean flag = false;
        Class targetClass = Class.forName(joinPoint.getTarget().getClass().getName());
        Method[] methods = targetClass.getMethods();
        for (Method method : methods) {
            if (method.getName().equals(joinPoint.getSignature().getName())) {
                if(method.isAnnotationPresent(PassLog.class)){
                    flag = true;
                    break;
                }
            }
        }
        return flag;
    }

    /**
     * 从joinpoint中取出SystemLogAnno注解类
     * @param joinPoint point
     * @return 模块及操作
     * @throws Exception 异常
     */
    private String[] getServiceMthodDescription(JoinPoint joinPoint, Object retVal,String type) throws Exception {
        Object[] arguments = joinPoint.getArgs();//用户入参
        Class targetClass = Class.forName(joinPoint.getTarget().getClass().getName());
        Method[] methods = targetClass.getMethods();
        String[] opertion = new String[3];
        for (Method method : methods) {
            if (method.getName().equals(joinPoint.getSignature().getName())) {
                Class[] clazzs = method.getParameterTypes();
                if (clazzs.length == arguments.length) {
                    if(type.equals("get")){
                        opertion[1] = method.getAnnotation(GetMapping.class).name();//模块
                    }else if(type.equals("post")){
                        opertion[1] = method.getAnnotation(PostMapping.class).name();//模块
                    }else if(type.equals("delete")){
                        opertion[1] = method.getAnnotation(DeleteMapping.class).name();//模块
                    }else if(type.equals("request")){
                        opertion[1] = method.getAnnotation(RequestMapping.class).name();//模块
                    }else if(type.equals("put")){
                        opertion[1] = method.getAnnotation(PutMapping.class).name();//模块
                    }else if(type.equals("patch")){
                        opertion[1] = method.getAnnotation(PatchMapping.class).name();//模块
                    }

                    if(method.getAnnotation(ResponseBody.class) != null || retVal != null){
                        try {
                            opertion[2] = Util.GSON.toJson(retVal);
                        }catch (Exception e){
                            e.printStackTrace();
                        }
                    }
                    break;
                }
            }
        }
        return opertion;
    }
}
