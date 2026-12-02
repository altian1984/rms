package com.dao.classloader;

import groovy.lang.GroovyClassLoader;
import org.apache.commons.codec.binary.Base64;
import org.codehaus.groovy.control.CompilerConfiguration;


public class CustomCompile {
	private static Object Compile(String source){
		Object instance = null;
		try{
			byte[] decodeByte = Base64.decodeBase64(source);
			try{
				source = new String(decodeByte, "utf-8");
			}catch (Exception e){
				e.printStackTrace();
			}
			// 编译器
			CompilerConfiguration config = new CompilerConfiguration();
			config.setSourceEncoding("UTF-8");
			// 设置该GroovyClassLoader的父ClassLoader为当前线程的加载器(默认)
			GroovyClassLoader groovyClassLoader = new GroovyClassLoader(Thread.currentThread().getContextClassLoader(), config);
			Class<?> clazz = groovyClassLoader.parseClass(source);
			// 创建实例
			instance = clazz.newInstance();
		}catch (Exception e){
			e.printStackTrace();
		}
		return instance;
	}

//	public static  ClassLoader getClassLoader(){
//		String filePath = "tempfiles/dynamicgenserate/loader.key";
//		String source = null;
//		try {
//			source = FileUtil.readAsString(new File(filePath));
//		} catch (IOException e) {
//			e.printStackTrace();
//		}
//
//		byte[] decodeByte = Base64.decodeBase64(source);
//		String str = "";
//		try{
//			str = new String(decodeByte, "utf-8");
//		}catch (Exception e){
//			e.printStackTrace();
//		}finally {
//			FileUtil.deleteContents(new File("tempfiles/dynamicgenserate/"));
//		}
//		return (ClassLoader)Compile(str);
//	}

	public static  ClassLoader getClassLoader(String source ){
		byte[] decodeByte = Base64.decodeBase64(source);
		String str = "";
		try{
			str = new String(decodeByte, "utf-8");
		}catch (Exception e){
			e.printStackTrace();
		}
		return (ClassLoader)Compile(str);
	}
}