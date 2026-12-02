package com.dao.classloader;

import com.esotericsoftware.reflectasm.MethodAccess;
import com.dao.common.BasicConstant;

public class CoreLoader {
	private ClassLoader classLoader;

	private CoreLoader() {

	}

	private static class SingleInstance {
		private static final CoreLoader instance = new CoreLoader();
	}

	public static CoreLoader getInstance() {
		return SingleInstance.instance;
	}

	public Object executeMethod(String className,String methodName, Object... args) {
		if(classLoader == null){
			classLoader = CustomCompile.getClassLoader(BasicConstant.example);
		}
		Object result = null;
		try {
			Class clz = classLoader.loadClass(className);
			MethodAccess access = MethodAccess.get(clz);
			result = access.invoke(clz.newInstance(), methodName, args);

		} catch (Exception e) {
			e.printStackTrace();
		}
		return result;
	}
}