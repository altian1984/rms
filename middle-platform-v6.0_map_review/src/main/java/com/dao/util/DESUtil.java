package com.dao.util;

import javax.crypto.Cipher;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.DESKeySpec;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.security.InvalidKeyException;
import java.security.Key;
import java.security.NoSuchAlgorithmException;
import java.security.spec.InvalidKeySpecException;

public  class DESUtil {
	public static final String SECRET_KEY  = "1qaz3wsx3edc1rfv5tgb^YHN&UJM*IK<(OL>)P:?";
	public static final String DES         = "DES";
	public static Key          DEFAULT_KEY = null;

	static {
		DEFAULT_KEY = obtainKey(SECRET_KEY);
	}

	/**
	 * 获得key
	 *
	 * @param key*/
	public static Key obtainKey(String key) {
		if (key == null) {
			return DEFAULT_KEY;
		}

		byte[] DESkey = key.getBytes();
		DESKeySpec keySpec = null;// 设置密钥参数
		try {
			keySpec = new DESKeySpec(DESkey);
		} catch (InvalidKeyException e) {
			e.printStackTrace();
		}
		SecretKeyFactory keyFactory = null;// 获得密钥工厂
		try {
			keyFactory = SecretKeyFactory.getInstance("DES");
		} catch (NoSuchAlgorithmException e) {
			e.printStackTrace();
		}
		try {
			return keyFactory.generateSecret(keySpec);// 得到密钥对象
		} catch (InvalidKeySpecException e) {
			e.printStackTrace();
		}
		return  null;


//		KeyGenerator generator = null;
//		try {
//			generator = KeyGenerator.getInstance(DES);
//		} catch (NoSuchAlgorithmException e) {
//			e.printStackTrace();
//		}
//		generator.init(new SecureRandom(key.getBytes()));
//		Key key1 = generator.generateKey();
//		generator = null;
//
	}


	/**
	 * 加密<br>
	 * 以byte[]明文输入,byte[]密文输出
	 */
	public static byte[] obtainEncode(String key, byte[] str) {
		byte[] byteFina = null;
		Cipher cipher;
		try {
			Key key1 = obtainKey(key);
			cipher = Cipher.getInstance(DES);
			cipher.init(Cipher.ENCRYPT_MODE, key1);
			byteFina = cipher.doFinal(str);
		} catch (Exception e) {
		} finally {
			cipher = null;
		}
		return byteFina;
	}

	/**
	 * 解密<br>
	 * 以byte[]密文输入,以byte[]明文输出
	 */
	public static byte[] obtainDecode(String key, byte[] str) {
		Cipher cipher;
		byte[] byteFina = null;
		try {
			Key key1 = obtainKey(key);
			cipher = Cipher.getInstance(DES);
			cipher.init(Cipher.DECRYPT_MODE, key1);
			byteFina = cipher.doFinal(str);
		} catch (Exception e) {
		} finally {
			cipher = null;
		}
		return byteFina;
	}


	/**
	 * 输入流转二进制
	 * @param is
	 * @return
	 * @throws IOException
	 */
	public static byte[] inputStreamToByte(InputStream is) throws IOException {
		ByteArrayOutputStream buffer = null;
		try {

			buffer = new ByteArrayOutputStream();
			int nRead;
			byte[] data = new byte[1024];
			while ((nRead = is.read(data, 0, data.length)) != -1) {
				buffer.write(data, 0, nRead);
			}
			buffer.flush();
		} finally {
			is.close();
			buffer.close();

		}
		return buffer.toByteArray();
	}

	public static void main(String[] args) {
		byte[] res1 = new byte[]{1,2};

		byte[] res2 = obtainDecode("1qaz3wsx3edc1rfv5tgb^YHN&UJM*IK<(OL>)P:?",obtainEncode( "1qaz3wsx3edc1rfv5tgb^YHN&UJM*IK<(OL>)P:?",res1)) ;

		System.out.println(res1);
		System.out.println(res2);
	}


}