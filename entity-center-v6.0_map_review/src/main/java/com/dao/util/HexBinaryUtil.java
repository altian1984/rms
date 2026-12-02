package com.dao.util;/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */

import java.nio.ByteBuffer;

/**
 * 字符串、二进制、十六进制转换工具
 * <p>
 * 在Java中字节与十六进制的相互转换主要思想有两点： 1、二进制字节转十六进制时，将字节高位与0xF0做"&"操作,然后再左移4位，
 * 得到字节高位的十六进制A;将字节低位与0x0F做"&"操作，得到低位的十六进制B， 将两个十六进制数拼装到一块AB就是该字节的十六进制表示。
 * 2、十六进制转二进制字节时，将十六进制字符对应的十进制数字右移动4为， 得到字节高位A;将字节低位的十六进制字符对应的十进制数字B与A做"|"运算，
 * 即可得到十六进制的二进制字节表示
 *
 * @author Wesley
 */
public class HexBinaryUtil {

    public static byte[] hexStringToByteArray(String hexString) {
        if (hexString == null || hexString.equals("")) {
            return null;
        }
        hexString = hexString.replaceAll("\\s", "").toUpperCase();
        int length = hexString.length() / 2;
        char[] hexChars = hexString.toCharArray();
        byte[] d = new byte[length];
        for (int i = 0; i < length; i++) {
            int pos = i * 2;
            d[i] = (byte) (charToByte(hexChars[pos]) << 4 | charToByte(hexChars[pos + 1]));
        }
        return d;
    }

    //byte转为十六进制字符串
    public static String byteToHexString(byte src) {
        StringBuilder stringBuilder = new StringBuilder("");
        int v = src & 0xff;
        String hv = Integer.toHexString(v);
        if (hv.length() < 2) {
            stringBuilder.append(0);
        }
        stringBuilder.append(hv);
        return stringBuilder.toString();
    }

    //byte数组转换为十六进制字符串
    public static String byteArrayToHexString(byte[] src) {
        StringBuilder stringBuilder = new StringBuilder("");
        if (src == null || src.length <= 0) {
            return null;
        }
        for (int i = 0; i < src.length; i++) {
            int v = src[i] & 0xFF;
            String hv = Integer.toHexString(v);
            if (hv.length() < 2) {
                stringBuilder.append(0);
            }
            stringBuilder.append(hv);
            if (i == 0 || i == 2 || i == 6 || i == 10 || i == 11) {
                stringBuilder.append("  ");
            } else {
                stringBuilder.append(" ");
            }
        }
        return stringBuilder.toString();
    }


    /**
     * Byte转Bit
     */
    public static String byteToBit(byte b) {
        return "" + (byte) ((b >> 7) & 0x1)
                + (byte) ((b >> 6) & 0x1)
                + (byte) ((b >> 5) & 0x1)
                + (byte) ((b >> 4) & 0x1)
                + (byte) ((b >> 3) & 0x1)
                + (byte) ((b >> 2) & 0x1)
                + (byte) ((b >> 1) & 0x1)
                + (byte) ((b >> 0) & 0x1);
    }

    public static int[] getBooleanArray(byte b) {
        int[] array = new int[8];
        for (int i = 7; i >= 0; i--) {
            array[i] = (byte) (b & 1);
            b = (byte) (b >> 1);
        }
        return array;
    }

    /**
     * Bit转Byte
     */
    public static byte BitToByte(String byteStr) {
        int re, len;
        if (null == byteStr) {
            return 0;
        }
        len = byteStr.length();
        if (len != 4 && len != 8) {
            return 0;
        }
        if (len == 8) {// 8 bit处理
            if (byteStr.charAt(0) == '0') {// 正数
                re = Integer.parseInt(byteStr, 2);
            } else {// 负数
                re = Integer.parseInt(byteStr, 2) - 256;
            }
        } else {//4 bit处理
            re = Integer.parseInt(byteStr, 2);
        }
        return (byte) re;
    }

    /**
     * Convert char to byte
     *
     * @param c char
     * @return byte
     */
    private static byte charToByte(char c) {
        return (byte) "0123456789ABCDEF".indexOf(c);
    }

    /*public static void main(String[] args) {
        String str = "二进制与十六进制互转测试";
        System.out.println("源字符串：" + str);
        String hexString = byteArrayToHexString(str.getBytes());
        System.out.println("转换为十六进制：" + hexString);
        byte[] bArray = hexStringToByteArray(hexString);
        System.out.println("将str的十六进制文件转换为二进制再转为String：" + new String(bArray));
    }*/


    /**
     * byte 转 short
     *
     * @param byte0
     * @param byte1
     * @return
     */
    public static short bytesToShort(byte byte0, byte byte1) {
        short shortVal = byte1;
        shortVal <<= 8;
        shortVal |= (byte0 & 0xff);
        return shortVal;
    }

    /**
     * bytes 转int
     *
     * @param byte0
     * @param byte1
     * @param byte2
     * @param byte3
     * @return
     */
    public static int bytesToInt(byte byte0, byte byte1, byte byte2, byte byte3) {
        int intVal = byte3 & 0xff;
        intVal = (intVal << 8) | (byte2 & 0xff);
        intVal = (intVal << 8) | (byte1 & 0xff);
        intVal = (intVal << 8) | (byte0 & 0xff);

        return intVal;
    }

    /**
     * bytes 转float
     *
     * @param byte0
     * @param byte1
     * @param byte2
     * @param byte3
     * @return
     */
    public static float bytesToFloat(byte byte0, byte byte1, byte byte2, byte byte3) {
        return Float.intBitsToFloat(bytesToInt(byte0, byte1, byte2, byte3));
    }


    public static byte[] intToBytes(int x) {
        ByteBuffer buffer = ByteBuffer.allocate(4);
        buffer.putInt(0, x);
        return buffer.array();
    }

    public static byte[] shortToBytes(short sNum) {
        byte[] bytesRet = new byte[2];
        bytesRet[0] = (byte) ((sNum >> 8) & 0xFF);
        bytesRet[1] = (byte) (sNum & 0xFF);
        return bytesRet;
    }

    /**
     * int转16进制字符串
     *
     * @param x
     * @return
     */
    public static String intToHexString(int x) {
        byte[] bytes = intToBytes(x);
        String s = byteArrayToHexString(bytes);
        return s;
    }

    public static String concatASCIIFilterNul(byte[] byteStr, int start, int end) {

        StringBuffer returnASCII = new StringBuffer();

        for (; start < end; start++) {
            byte tmp = byteStr[start];
            if (tmp != 0x00) {
                returnASCII.append((char) tmp);
            }
        }

        return returnASCII.length() > 0 ? returnASCII.toString() : null;

    }

    public static String concatASCII(byte[] byteStr, int start, int end) {

        StringBuffer returnASCII = new StringBuffer();

        for (; start < end; start++) {
            byte tmp = byteStr[start];
            returnASCII.append((char) tmp);
        }
        return returnASCII.length() > 0 ? returnASCII.toString() : null;
    }


    public static byte[] StringToBytes(String msg) {
        char[] charArray = msg.toCharArray();
        int length = charArray.length;
        byte[] message = new byte[length];
        for (int i = 0; i < length; i++) {
            message[i] = (byte) charArray[i];
        }
        return message;
    }

     /**
      * 将整数转换为对应的8位二进制字符串
      */
      public static int[] binaryString(int num) {
          StringBuilder result = new StringBuilder();
          int flag = 1 << 7;
          for (int i = 0; i < 8; i++) {
              int val = (flag & num) == 0 ? 0 : 1;
              result.append(val);
              num <<= 1;
          }
          int[] i = new int[8];
          for (int j = 0; j < result.length(); j++) {
              i[j] = Integer.valueOf(result.substring(j,j+1));
          }
          return i;
      }
}
