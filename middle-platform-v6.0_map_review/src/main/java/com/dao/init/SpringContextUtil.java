package com.dao.init;

import com.dao.vehicle.VehicleCommandHandler;
import org.springframework.beans.BeansException;
import org.springframework.context.ApplicationContext;
import org.springframework.context.ApplicationContextAware;
import org.springframework.stereotype.Component;

@Component
public class SpringContextUtil implements ApplicationContextAware {

    private static ApplicationContext applicationContext;

    /*
     * 实现ApplicationContextAware接口的回调方法，设置上下文环境
     *
     * @param applicationContext
     */
    public void setApplicationContext(ApplicationContext applicationContext) {
        SpringContextUtil.applicationContext = applicationContext;
    }

    /**
     * @return ApplicationContext
     */
    public static ApplicationContext getApplicationContext() {
        return applicationContext;
    }

    /**
     * 获取小车指令对象
     * @param name
     * @return
     * @throws BeansException
     */
    public static VehicleCommandHandler getVehicleCommandBean(String name) throws BeansException{
        try {
            return (VehicleCommandHandler) applicationContext.getBean(name);
        } catch (Exception ex) {
            return null;
        }
    }
}
