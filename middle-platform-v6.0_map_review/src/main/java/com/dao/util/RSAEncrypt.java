package com.dao.util;

import org.apache.commons.codec.binary.Base64;

import javax.crypto.Cipher;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.X509EncodedKeySpec;
import java.util.HashMap;
import java.util.Map;

public class RSAEncrypt {
    private static Map<Integer, String> keyMap = new HashMap<Integer, String>();  //用于封装随机产生的公钥与私钥

    public static String publicKey = "MIGfMA0GCSqGSIb3DQEBAQUAA4GNADCBiQKBgQCRFGVd4c7J3gWGvnopFCMjCY+E+kJbPJsY/mcj7kgwLtfcDsxKaXfpQuuekrL27/g2Q8jfFStZXCfubqHXIeFsw1k/vjvq0+aCpESUgznzPsVTDWxtblERLNvkiTlBo5vMzl/HIhUos9Q8ZhlQCQDF+vns66hsaoe5J1BQLra7rQIDAQAB";

    public static String privateKey = "MIICdQIBADANBgkqhkiG9w0BAQEFAASCAl8wggJbAgEAAoGBAJEUZV3hzsneBYa+eikUIyMJj4T6Qls8mxj+ZyPuSDAu19wOzEppd+lC656Ssvbv+DZDyN8VK1lcJ+5uodch4WzDWT++O+rT5oKkRJSDOfM+xVMNbG1uUREs2+SJOUGjm8zOX8ciFSiz1DxmGVAJAMX6+ezrqGxqh7knUFAutrutAgMBAAECgYAiRutcLwmocChmGYLLSdKzaILcLDSZUcxjL1g3CQlNOQQPHf/uZNTL69+3a3mVFkVSrNk8u8euKTPWBZV/OqYDrP6uXyTZ5uGVKtoKTPFIcLVl5sqngNYizVXZCChyf9tAfKtagGSIkBa0H2e0zE5DN1U/Ht/ZuU610ENwvuHLgQJBANNw7XYMasET4y6aoFk2XrWm0ZSsCh2ePaWwLz3LBNBUhsN2KrnYiRSb3F/Kc/zeGhXvJ2TcHgZvYkQeJcWpFMkCQQCvp1LH5prLrCH/oUV1R6yTNQONPlU8w/XtASVKWRjpAdQY3oOtfmjre8LKypcz9oCvAQJuzxLrIYvgdrqKm1XFAkAxtReuK+cg8vryptlRf82uKMSWjgdmxR+7BvtkLIk6LNTtuKb8v+IiHS4muuKfrNs3Et0RAgpw+tiAKRI6MLC5AkBfIFqwb669RodTDV+0WBCZ2EgIIg2/TtDMfaZYUVAwQBFBNqBRQPhJL0ka0gR427JtFDrhD7vLIuvBsAruLZmRAkBjafooe+GIysOG7fyCrFhEnkZXgTPbbW/t+4vxmyvejYBVdzfw1mOQ9wgHgTKFncq6RzaIUNdgqb1L83vzDZ1B";

    public static String publicCertificateKey = "MIGfMA0GCSqGSIb3DQEBAQUAA4GNADCBiQKBgQCYBmVmTUzEGdCithTZqa5C97otZO6T7JhjaTHyZYqcs+RNaPHAu6b1jPfIr7dPZvzzyMPphnHcdJPKdvMiQP7dWHMHrJDGMsPn8i2NitU2snZ12p5TwW5FVfh3Fp7Wfbs7nAn142txCF4PD9Ye1/RxLwd4otfqunZeXA8lhLqG7QIDAQAB";

    public static String privateCertificateKey = "MIICdwIBADANBgkqhkiG9w0BAQEFAASCAmEwggJdAgEAAoGBAJgGZWZNTMQZ0KK2FNmprkL3ui1k7pPsmGNpMfJlipyz5E1o8cC7pvWM98ivt09m/PPIw+mGcdx0k8p28yJA/t1YcweskMYyw+fyLY2K1TaydnXanlPBbkVV+HcWntZ9uzucCfXja3EIXg8P1h7X9HEvB3ii1+q6dl5cDyWEuobtAgMBAAECgYEAkPIAOdLXr10BnDFIneL3ICh7nQ5PnkAFZzsEAR2pVBD8SoYVgXIpFJNsKC7I8u65nGG90Oh7pPqNcouI8w7PL5ZE37UAH0CO7idqZkRbsVU8cX06ZVXNSP19V+mTx4IJTL0YcqI0X2nHUv7Sl6Y7osl5aJziR9Q5AGnMNww3oq0CQQDe88Q8K/ZETck1ecmrwqYklgUeX0uPOyW3/TtT4SEdwmmPS/xDXQrwu/LLJRMtD8yfNs83H7IXaed7XO+dHQYLAkEAro8yWun83D3KtOIFeBt3+xUtiKt14TU/IMBqXknTMYiPW4KKkMyOyG5yya5s+LwR//xPijrz+1CWHjfMJLkZ5wJBAJ0JVBIR4P8RTwT0iGEL1Fx2sppHAwCa56Flo3EcZGgCtLlzCvcjxP31VDlUHuKhez41q9Sm5ZjqRlq1Bi1C8SsCQCCKTy/FeL6xwizwCWb3b+ldbEyS8fmWjHsVg36qMnWEaHz9m8kcaO2SMVHJc0T3Aj//D/DLxpmtzx449pRN8TcCQHD0k0h27BdN9gRs62BPWM2laRchD/HekgsPxuW7c4UxA5j6WsBYiQ9effq0dijs0SMDJ0uNJEgptCAZi483zl4=";

    public static void main(String[] args) throws Exception {
        //生成公钥和私钥
        genKeyPair();
        //加密字符串
//        String message = "df723820";
        String message = "{\"manufacturer\":\"Dell Inc.\",\"model\":\"PowerEdge R740\",\"serialnumber\":\"unknown\",\"identifier\":\"Intel64 Family 6 Model 85 Stepping 7\",\"applyToken\":\"[\\\"c6S/qKj/ckzbiuLDAg524KZQFhUgOi2xqQD4uuDV2ckmMnzhn8zic2RQp6Ynv4LpJe365vYSTeg6XWHaohC1bz4cYEeiQt07YW1jkc5IsOmFON+Eqol9zaxGAXSCHeQxFXkmj3iFVaodKfy0EMlDqrp0g6MfHawWFSanBeebNTM8rXtWYqMWFlGfxFlHUhP6LJqOSPu6iY97+y34C+Bo4VhjOdoPpoNmc1mX+jZS7wawPjMxyaZEavs5l/Uf8MZRIQmL5bOyLWBny/sV8ewp7qer7/fa6opTfbntpXPmlhjVosY5W7nKxfR2qEDFq7xnzs6fVUMY0yrDWm7rH5Zh139vgAEDH/Lq82Sdo3uGSLAsg1L+NY2i4HvtFzlfBDCqmorFGnm64qAQM/A/lR4pUUx0Vcv5Aljhr3cZXoAwp3K3MbEKxPPPLC27YwWkBonIt94zgmEELTH3id3xmCvayFc9C6miN8xMH7KRFIJG8leC5pamKqOeHLpSQ2vKTe0N\\\"]\",\"companyName\":\"南通\",\"type\":\"0\",\"lastDay\":1677513600,\"authorizedCompany\":\"南通牧星智能科技有限公司\",\"authorizedBy\":\"Cathy\",\"authorizedNo\":\"M20220214C1\",\"authorizedTime\":1644768000,\"virtualVehicleLimit\":3000,\"realVehicleLimit\":3000,\"totalVehicleLimit\":3000,\"isHighAvailable\":false,\"siteLimit\":100,\"mapLimit\":200,\"logicPerMapLimit\":200,\"scopePerLogicLimit\":200,\"cellsPerLogicLimit\":50000,\"adminType\":2,\"supportvehicleTypes\":[\"LatentLifting\"],\"version\":\"3.7.0\"}";
        //         message = "南通牧星智能科技有限公司南通牧星智能科技有限公司南通牧星智能科技有限公司南通牧星智能科技有限公司南通牧星智能科技有限公司南通牧星智能科技有限公司南通牧星智能科技有限公司南通牧星智能科技有限公司";
//        System.out.println("随机生成的公钥为:" + keyMap.get(0));
//        System.out.println("随机生成的私钥为:" + keyMap.get(1));
        System.out.println("公钥为:" + publicKey);
        System.out.println("私钥为:" + privateKey);
        String messageEn = encrypt(message, publicKey);
        System.out.println(message + "\t加密后的字符串为:" + messageEn);
//        messageEn = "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";
        String messageDe = decrypt(messageEn, privateKey);
        System.out.println("还原后的字符串为:" + messageDe);
    }

    /**
     * 随机生成密钥对
     *
     * @throws NoSuchAlgorithmException
     */
    public static void genKeyPair() throws NoSuchAlgorithmException {
        // KeyPairGenerator类用于生成公钥和私钥对，基于RSA算法生成对象
        KeyPairGenerator keyPairGen = KeyPairGenerator.getInstance("RSA");
        // 初始化密钥对生成器，密钥大小为96-1024位
        keyPairGen.initialize(1024, new SecureRandom());
        // 生成一个密钥对，保存在keyPair中
        KeyPair keyPair = keyPairGen.generateKeyPair();
        RSAPrivateKey privateKey = (RSAPrivateKey) keyPair.getPrivate();   // 得到私钥
        RSAPublicKey publicKey = (RSAPublicKey) keyPair.getPublic();  // 得到公钥
        String publicKeyString = new String(Base64.encodeBase64(publicKey.getEncoded()));
        // 得到私钥字符串
        String privateKeyString = new String(Base64.encodeBase64((privateKey.getEncoded())));
        // 将公钥和私钥保存到Map
        keyMap.put(0, publicKeyString);  //0表示公钥
        keyMap.put(1, privateKeyString);  //1表示私钥
    }

    /**
     * RSA公钥加密
     *
     * @param str       加密字符串
     * @param publicKey 公钥
     * @return 密文
     * @throws Exception 加密过程中的异常信息
     */
    public static String encrypt(String str, String publicKey) throws Exception {
        //base64编码的公钥
        byte[] decoded = Base64.decodeBase64(publicKey);
        RSAPublicKey pubKey = (RSAPublicKey) KeyFactory.getInstance("RSA").generatePublic(new X509EncodedKeySpec(decoded));
        //RSA加密
        Cipher cipher = Cipher.getInstance("RSA");
        cipher.init(Cipher.ENCRYPT_MODE, pubKey);

        byte[] oBytes = str.getBytes("UTF-8");
        int length = str.length();
        StringBuffer encryptResult = new StringBuffer();
        if (length >= 30) {
            // 加密时超过117字节就报错。为此采用分段加密的办法来加密
            byte[] enBytes = null;

            for (int i = 0; i < length; i += 30) {
                int endIndex = i + 30;
                if (endIndex > length) {
                    endIndex = length;
                }
                String substring = str.substring(i, endIndex);
                // 注意要使用2的倍数，否则会出现加密后的内容再解密时为乱码
                byte[] doFinal = cipher.doFinal(substring.getBytes(StandardCharsets.UTF_8));
                if (!encryptResult.toString().isEmpty()) {
                    encryptResult.append(",,,");
                }
                encryptResult.append(Base64.encodeBase64String(doFinal));
            }
            String outStr = encryptResult.toString();
            return outStr;

        } else {
            String outStr = Base64.encodeBase64String(cipher.doFinal(oBytes));
            return outStr;
        }
    }


    /**
     * RSA私钥解密
     *
     * @param str        加密字符串
     * @param privateKey 私钥
     * @return 铭文
     * @throws Exception 解密过程中的异常信息
     */
    public static String decrypt(String str, String privateKey) throws Exception {
        if (null != str && str.contains(",,,")) {
            StringBuffer outBuffer = new StringBuffer();
            String[] array = str.split(",,,");
            for (String decrypt : array) {
                //64位解码加密后的字符串
                byte[] inputByte = Base64.decodeBase64(decrypt.getBytes("UTF-8"));
                //base64编码的私钥
                byte[] decoded = Base64.decodeBase64(privateKey);
                RSAPrivateKey priKey = (RSAPrivateKey) KeyFactory.getInstance("RSA").generatePrivate(new PKCS8EncodedKeySpec(decoded));
                //RSA解密
                Cipher cipher = Cipher.getInstance("RSA");
                cipher.init(Cipher.DECRYPT_MODE, priKey);

                String outStr = new String(cipher.doFinal(inputByte));
                outBuffer.append(outStr);
            }
            return outBuffer.toString();
        } else {
            if (null != str) {
                //64位解码加密后的字符串
                byte[] inputByte = Base64.decodeBase64(str.getBytes("UTF-8"));
                //base64编码的私钥
                byte[] decoded = Base64.decodeBase64(privateKey);
                RSAPrivateKey priKey = (RSAPrivateKey) KeyFactory.getInstance("RSA").generatePrivate(new PKCS8EncodedKeySpec(decoded));
                //RSA解密
                Cipher cipher = Cipher.getInstance("RSA");
                cipher.init(Cipher.DECRYPT_MODE, priKey);

                String outStr = new String(cipher.doFinal(inputByte));
                return outStr;
            }
        }
        return null;
    }

//    /**
//     * RSA公钥加密
//     *
//     * @param str       加密字符串
//     * @param publicKey 公钥
//     * @return 密文
//     * @throws Exception 加密过程中的异常信息
//     */
//    public static String encrypt(String str, String publicKey) throws Exception {
//        //base64编码的公钥
//        byte[] decoded = Base64.decodeBase64(publicKey);
//        RSAPublicKey pubKey = (RSAPublicKey) KeyFactory.getInstance("RSA").generatePublic(new X509EncodedKeySpec(decoded));
//        //RSA加密
//        Cipher cipher = Cipher.getInstance("RSA");
//        cipher.init(Cipher.ENCRYPT_MODE, pubKey);
//
//        byte[] oBytes = str.getBytes("UTF-8");
//        if (oBytes.length >= 48) {
//            // 加密时超过117字节就报错。为此采用分段加密的办法来加密
//            byte[] enBytes = null;
//
//            for (int i = 0; i < oBytes.length; i += 48) {
//                int endIndex = i + 48;
//                if (i + 48 > oBytes.length) {
//                    endIndex = oBytes.length;
//                }
//                // 注意要使用2的倍数，否则会出现加密后的内容再解密时为乱码
//                byte[] doFinal = cipher.doFinal(ArrayUtils.subarray(oBytes, i, endIndex));
//                enBytes = ArrayUtils.addAll(enBytes, doFinal);
//            }
//            String outStr = Base64.encodeBase64String(enBytes);
//            return outStr;
//
//        } else {
//            String outStr = Base64.encodeBase64String(cipher.doFinal(oBytes));
//            return outStr;
//        }
//    }
//
//
//    /**
//     * RSA私钥解密
//     *
//     * @param str        加密字符串
//     * @param privateKey 私钥
//     * @return 铭文
//     * @throws Exception 解密过程中的异常信息
//     */
//    public static String decrypt(String str, String privateKey) throws Exception {
//        //64位解码加密后的字符串
//        byte[] inputByte = Base64.decodeBase64(str.getBytes("UTF-8"));
//        //base64编码的私钥
//        byte[] decoded = Base64.decodeBase64(privateKey);
//        RSAPrivateKey priKey = (RSAPrivateKey) KeyFactory.getInstance("RSA").generatePrivate(new PKCS8EncodedKeySpec(decoded));
//        //RSA解密
//        Cipher cipher = Cipher.getInstance("RSA");
//        cipher.init(Cipher.DECRYPT_MODE, priKey);
//
//        if (inputByte.length >= 128) {
//            // 解密时超过128字节就报错。为此采用分段解密的办法来解密
//            StringBuilder sb = new StringBuilder();
//            for (int i = 0; i < inputByte.length; i += 128) {
//                int endIndex = i + 128;
//                if (endIndex >= inputByte.length) {
//                    endIndex = inputByte.length;
//                }
//                byte[] doFinal = cipher.doFinal(ArrayUtils.subarray(inputByte, i, endIndex));
//                sb.append(new String(doFinal));
//            }
//            return sb.toString();
//
//        }
//
//        String outStr = new String(cipher.doFinal(inputByte));
//        return outStr;
//    }
}