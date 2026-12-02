package com.dao.classloader;

import com.dao.util.DESUtil;
import org.springframework.core.io.ClassPathResource;

import java.io.IOException;
import java.io.InputStream;

public class CustomClassLoadre extends ClassLoader {

	@Override
	protected Class<?> findClass(String name) throws ClassNotFoundException {
		Class<?> clz = findLoadedClass(name);
		//先查询有没有加载过这个类。如果已经加载，则直接返回加载好的类。如果没有，则加载新的类。
		if (clz != null) {
			return clz;
		}
		String[] classNameList = name.split("\\.");
		String classFileName = classNameList[classNameList.length - 1];
		if (classFileName.endsWith("MethodAccess") || !classFileName.endsWith("_ORI#")) {
			return Thread.currentThread().getContextClassLoader().loadClass(name);
		}
		if(name.endsWith("_ORI#")){
			name = name.replaceAll("_ORI#", "");
			classFileName = classFileName.replaceAll("_ORI#", "");
		}
		ClassLoader parent = this.getParent();
		try {
			//委派给父类加载
			clz = parent.loadClass(name);
		} catch (Exception e) {
			//log.warn("parent load class fail："+ e.getMessage(),e);
		}
		if (clz != null) {
			return clz;
		} else {


			byte[] classData = null;
			ClassPathResource classPathResource = new ClassPathResource("coreclass/" + classFileName + ".clz");
			InputStream is = null;
			try {
				is = classPathResource.getInputStream();
				classData = DESUtil.obtainDecode("1qaz3wsx3edc1rfv5tgb^YHN&UJM*IK<(OL>)P:?",DESUtil.inputStreamToByte(is));
			} catch (Exception e) {
				e.printStackTrace();
			} finally {
				try {
					if (is != null) {
						is.close();
					}
				} catch (IOException e) {
					e.printStackTrace();
				}
			}
			if (classData == null) {
				throw new ClassNotFoundException();
			} else {
				clz = defineClass(name, classData, 0, classData.length);
			}
			return clz;
		}
	}


}
