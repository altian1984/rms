package com.dao.util;

import com.dao.memory.GlobalMemory;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeansException;
import org.springframework.context.ApplicationContext;
import org.springframework.context.ApplicationContextAware;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.Map;


@Component
@Slf4j
public class SpringUtil implements ApplicationContextAware {
    private static ApplicationContext applicationContext;

    @Override
    public void setApplicationContext(ApplicationContext applicationContext) throws BeansException {
        if (SpringUtil.applicationContext == null) {
            SpringUtil.applicationContext = applicationContext;
        }
    }

    public static ApplicationContext getApplicationContext() {
        return applicationContext;
    }

    public static Object getBean(String name) {
        if(GlobalMemory.beanMap.containsKey(name)){
            return GlobalMemory.beanMap.get(name);
        }
        if (getApplicationContext().containsBean(name)) {
            Object bean = getApplicationContext().getBean(name);
            GlobalMemory.beanMap.put(name,bean);
            return bean;
        } else {
            return null;
        }
    }

    public static <T> T getBean(Class<T> clazz) {
        if (applicationContext!=null){
            String name = GlobalMemory.beanNameMap.get(clazz.getName());
            if(name == null){
                String[] names = applicationContext.getBeanNamesForType(clazz);
                if(names.length > 0){
                    name = names[0];
                    GlobalMemory.beanNameMap.put(clazz.getName(), name);
                }
            }
            if(name != null){
                return getBean(name,clazz);
            }
        }
        return null;
    }

    /**
     * 查询包含当前接口clazz的实现类
     *
     * @param clazz
     * @return
     * @param <T>
     */
    public static <T> Collection<T> getBeansOfType(Class<T> clazz) {
        Map<String, T> beansOfType = applicationContext.getBeansOfType(clazz);
        if (beansOfType.isEmpty()) {
            return null;
        }
        return beansOfType.values();
    }



    public static <T> T getBean(String name, Class<T> clazz) {
        if(GlobalMemory.beanMap.containsKey(name)){
            Object cached = GlobalMemory.beanMap.get(name);
            if(cached != null){
                return (T)cached;
            }else{
                return null;
            }
        }
        if(applicationContext.containsBean(name)){
            T bean = getApplicationContext().getBean(name, clazz);
            GlobalMemory.beanMap.put(name,bean);
            return bean;
        }
        return null;
    }

    public static <T> T getBeanByName(String name, Class<T> clazz) {
        try {
            return getBean(name,clazz);
        }catch (Exception e){
            return null;
        }
    }
}