package com.dao.common.annotation;

import org.springframework.beans.BeansException;
import org.springframework.beans.factory.config.BeanPostProcessor;
import org.springframework.cglib.proxy.Enhancer;
import org.springframework.cglib.proxy.MethodInterceptor;
import org.springframework.context.ApplicationContext;
import org.springframework.context.ApplicationContextAware;
import org.springframework.stereotype.Component;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;

@Component
public class LazyInjectOnceProcessor implements BeanPostProcessor, ApplicationContextAware {

	private ApplicationContext applicationContext;

	@Override
	public Object postProcessBeforeInitialization(Object bean, String beanName) {
		injectLazyOnceFields(bean);
		return bean;
	}

	private void injectLazyOnceFields(Object bean) {
		Class<?> clazz = bean.getClass();
		while (clazz != null && clazz != Object.class) {
			for (Field field : clazz.getDeclaredFields()) {
				LazyInjectOnce annotation = field.getAnnotation(LazyInjectOnce.class);
				if (annotation != null) {
					field.setAccessible(true);
					Class<?> fieldType = field.getType();
					String qualifier = annotation.qualifier();

					Object proxy;

					if (fieldType.isInterface()) {
						// JDK Proxy
						proxy = Proxy.newProxyInstance(
								fieldType.getClassLoader(),
								new Class[]{fieldType},
								(proxyObj, method, args) -> {
									Object realBean = getRealBean(fieldType, qualifier);
									field.set(bean, realBean);
									return method.invoke(realBean, args);
								});
					} else {
						// CGLIB Proxy
						Enhancer enhancer = new Enhancer();
						enhancer.setSuperclass(fieldType);
						enhancer.setCallback((MethodInterceptor) (obj, method, args, proxyMethod) -> {
							Object realBean = getRealBean(fieldType, qualifier);
							field.set(bean, realBean);
							Method realMethod = fieldType.getMethod(method.getName(), method.getParameterTypes());
							return realMethod.invoke(realBean, args);
						});

						proxy = enhancer.create();
					}

					try {
						field.set(bean, proxy);
					} catch (IllegalAccessException e) {
						throw new RuntimeException("Failed to set proxy on field: " + field, e);
					}
				}
			}
			clazz = clazz.getSuperclass();
		}
	}

	private Object getRealBean(Class<?> type, String qualifier) {
		return qualifier == null || qualifier.isEmpty()
				? applicationContext.getBean(type)
				: applicationContext.getBean(qualifier, type);
	}

	@Override
	public void setApplicationContext(ApplicationContext applicationContext) throws BeansException {
		this.applicationContext = applicationContext;
	}
}
