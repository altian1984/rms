package com.dao.classloader;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;

public class EncryptUtilsOld {

	private static String secretKey = "test123456lyb-geek1603895713759";

	private EncryptUtilsOld(){}


	public static void encrypt(String classFileSrcPath,String classFileDestPath) {
		System.out.println(secretKey);
		FileInputStream fis = null;
		FileOutputStream fos = null;

		File destFile = new File(classFileDestPath);
		if(!destFile.getParentFile().exists()){
			destFile.getParentFile().mkdirs();
		}
		if(!destFile.exists()){
			try {
				destFile.createNewFile();
			} catch (IOException e) {
				e.printStackTrace();
			}
		}

		try {
			fis = new FileInputStream(classFileSrcPath);
			fos = new FileOutputStream(	destFile);
			int len;
			String[] arrs = secretKey.split("lyb-geek");
			long key = Long.valueOf(arrs[1]);
			System.out.println("key:"+key);
			while((len = fis.read())!=-1){
				byte data = (byte)(len + key + secretKey.length());
				fos.write(data);
			}
		} catch (Exception e) {
			e.printStackTrace();
		}finally {
			if(fis != null){
				try {
					fis.close();
				} catch (IOException e) {
					e.printStackTrace();
				}
			}

			if(fos != null){
				try {
					fos.close();
				} catch (IOException e) {
					e.printStackTrace();
				}
			}
		}

	}

}
