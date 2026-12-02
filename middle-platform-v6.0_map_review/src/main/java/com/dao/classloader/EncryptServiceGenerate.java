package com.dao.classloader;

public class EncryptServiceGenerate {

	public static void main(String[] args) {
		String classFileSrcPath = TestEncrypt.class.getResource("TestEncrypt.class").toString().replaceFirst("file:", "");
//		System.out.println(TestEncrypt.class.getResource("TestEncrypt.class"));
//		System.out.println(	TestEncrypt.class.getProtectionDomain().getCodeSource().getLocation().getPath());
		System.out.println("classFileSrcPath:--->"+classFileSrcPath);
		String classFileDestDir = TestEncrypt.class.getProtectionDomain().getCodeSource().getLocation().getPath()+"META-INF/services/";
		System.out.println("classFileDestDir:--->"+classFileDestDir);
		String classFileDestPath = classFileDestDir + "com.dao.classloader.TestEncrypt.lyb";
		EncryptUtilsOld.encrypt(classFileSrcPath,classFileDestPath);
	}




	private static String classFileSrcPath(String className) {

		String basePath = EncryptServiceGenerate.class.getResource("").getPath();
		String projectPath = basePath.substring(0, basePath.indexOf("/target"));
		String classFileSrcPath = projectPath + "/"+ className + ".class";
		return classFileSrcPath;
	}
}