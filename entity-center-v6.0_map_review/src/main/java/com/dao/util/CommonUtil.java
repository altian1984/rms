package com.dao.util;

import com.google.gson.Gson;
import com.google.gson.JsonParser;

import java.lang.reflect.Field;
import java.util.HashMap;
import java.util.Map;

public class CommonUtil {

    public final static Gson GSON = new Gson();
    public final static JsonParser jsonParser = new JsonParser();

    public static float distanceFromLastCell;
    public static byte status;

    /**
     * 将MQ消息转换为指定对象
     *
     * @param body
     * @param classOfT
     * @param <T>
     * @return
     */
    public static <T> T toObject(byte[] body, Class<T> classOfT) {
        if (body != null) {
            return GSON.fromJson(new String(body), classOfT);
        } else {
            return null;
        }
    }

    public static String obj2JsonString(Object obj) {
        if (obj == null) {
            return "";
        }
        String res = "";
        try {
            res = GSON.toJson(obj);
        } catch (Exception e) {
            e.printStackTrace();
        }
        return res;
    }

    public static Map<String, Object> object2Map(Object bean) {
        try {
            Map<String, Object> map = new HashMap<String, Object>();
            Class beanClazz = bean.getClass();
            while (beanClazz != Object.class) {
                Field[] fields = beanClazz.getDeclaredFields();
                for (Field field : fields) {
                    field.setAccessible(true);
                    map.put(field.getName(), field.get(bean));
                }
                beanClazz = beanClazz.getSuperclass();
            }
            return map;
        } catch (IllegalAccessException e) {
            e.printStackTrace();
            return null;
        }
    }

    /**
     * 字节（整型为正整数）以二进制字符串显示
     *
     * @param b
     * @return
     */
    public static String byte2BinaryString(byte b) {
        if (b < 0) {
            return "";
        }
        String tmp = Integer.toBinaryString(b & 0xff);
        for (int i = 0, len = tmp.length(); i < 8 - len; i++) {
            tmp = "0" + tmp;
        }
        return tmp;
    }

    /**
     * 将重量转换为重量等级
     *
     * @param weight
     * @return
     */
    public static int getWeightClassByWeight(float weight) {
        if (weight <= 0) {
            return 0;
        }
        return (int) (Math.floor(weight / 100) + 1);
    }

    /**
     * 根据角度转换  顺时针 0- 0  1- 90  2-180 3-270
     *
     * @param theta
     * @return
     */
    public static int thetaToDirection(float theta) {
        theta = theta % 360;
        if (theta < 0) {
            theta = theta + 360;
        }
        if ((45 >= theta && theta >= 0) || theta >= 315) {
            return 0;
        }
        if (135 >= theta && theta >= 45) {
            return 1;
        }
        if (225 >= theta && theta >= 135) {
            return 2;
        }
        if (315 >= theta && theta >= 225) {
            return 3;
        }
        return 0;
    }

    /**
     * 给小车的角度转化为int类型
     *
     * @param theta
     * @return
     */
    public static int thetaToAdjust(float theta) {
        return (int) theta;
//        theta = theta % 360;
//        if(theta<0){
//            theta = theta+360;
//        }
//        if( (45>=theta && theta >=0) || theta>=315){
//            return 0;
//        }
//        if( 135>=theta && theta >=45){
//            return 90;
//        }
//        if( 225>=theta && theta >=135){
//            return 180;
//        }
//        if( 315>=theta && theta >=225){
//            return 270;
//        }
//        return 0;
    }

    public static boolean isRightAngle(int ordinalAngle) {
        if ((ordinalAngle % 90) == 0)
            return true;
        else
            return false;
    }

    public static boolean isOrdinal(float angle) {
        int ordinalAngle = (int) angle;
        return isRightAngle(ordinalAngle);
    }

    /**
     * 将对象转整数，除整形的最小数之外
     *
     * @param obj
     * @return
     */
    public static int object2Int(Object obj) {
        if (obj == null) {
            return Integer.MIN_VALUE;
        }
        int res = Integer.MIN_VALUE;
        try {
            res = Integer.parseInt(String.valueOf(obj));
        } catch (NumberFormatException e) {
            e.printStackTrace();
        }
        return res;
    }

    public static boolean isInteger(String value) {
        try {
            Integer.parseInt(value);
            return true;
        } catch (NumberFormatException e) {
            return false;
        }
    }

    public static int bytesToInt(byte[] messageBytes, int start, int len) {
        assert len >= 1;
        int res = messageBytes[start];
        for (int i = 1; i < len; i++) {
            res = ((res << 8) | (messageBytes[start + i] & 0xff));
        }
        return res;
    }

    public static String concatASCIIFilterNul(byte[] byteStr, int start, int end) {

        StringBuffer returnASCII = new StringBuffer();

        for (; start < end; start++) {
            byte tmp = byteStr[start];
            if (tmp != 0x00) {
                returnASCII.append((char) tmp);
            }
        }

        return returnASCII.length() > 0 ? returnASCII.toString() : "";

    }

    /**
     * 将角度转换为正常度数（0-360）
     *
     * @param angle
     * @return
     */
    public static int transferAngleToNormal(int angle) {
        if (angle == 0) {
            return angle;
        } else if (angle > 0) {
            return angle - angle / 360 * 360;
        } else {
            return angle + ((-1) * angle / 360 + 1) * 360;
        }
    }

    public static String getLicenseFromCode(String code) {
        String subLicenseId = code.substring(0, 4);
        subLicenseId = deLicenseId(subLicenseId);
        System.out.println("subLicenseId: " + subLicenseId);
        return subLicenseId;
    }

    public static String getDateFromCode(String code) {
        String date = code.substring(4);

        String dd = date.substring(date.length() - 1);
        int day = Integer.valueOf(convertStringToAscii(dd)) - 64;
        if (day > 25) {
            day = day - 7;
        }
        System.out.println("Code中日期day: " + day);

        String mm = date.substring(date.length() - 2, date.length() - 1);
        int month = Integer.valueOf(convertStringToAscii(mm)) - 64;
        System.out.println("Code中日期month: " + month);

        String yy = date.substring(0, date.length() - 2);

        int year = hexToDecimal(yy) + 2000;
        System.out.println("Code中日期year: " + year);

        String codeMonth = String.valueOf(month).length() == 1 ? "0" + String.valueOf(month) : String.valueOf(month);
        String codeDay = String.valueOf(day).length() == 1 ? "0" + String.valueOf(day) : String.valueOf(day);
        String codeDate = String.valueOf(year) + codeMonth + codeDay;
        System.out.println("codeDate: " + codeDate);
        return codeDate;
    }

    // 将字符串转换为ASCII码 - 65
    private static String convertStringToAscii(String input) {
        int result = 1;
        String sum = "";
        for (char ch : input.toCharArray()) {
            int asc = (int) ch;
            sum = sum + String.valueOf(asc);
        }
        return sum;
    }

    // 将十六进制字符串转换为十进制整数
    private static int hexToDecimal(String hexString) {
        // 使用Integer.parseInt将十六进制字符串转换为十进制整数
        return Integer.parseInt(hexString, 16);
    }

    private static String deLicenseId(String licenseId) {
        String newLicenseId = "";
        for (char ch : licenseId.toCharArray()) {
            int asc = (int) ch;
            if (48 <= asc && asc <= 57) {
                asc = asc + 49;
                newLicenseId = newLicenseId + restoreStringFromAscii(asc);
            } else if (65 <= asc && asc <= 90) {
                asc = asc - 20;
                newLicenseId = newLicenseId + restoreStringFromAscii(asc);
            } else if (97 <= asc && asc <= 122) {
                asc = asc + 5;
                newLicenseId = newLicenseId + restoreStringFromAscii(asc);
            } else {
                newLicenseId = newLicenseId + restoreStringFromAscii(asc);
            }
        }
        return newLicenseId;
    }

    // 从ASCII码还原字符串
    private static String restoreStringFromAscii(int asciiSum) {
        StringBuilder restoredString = new StringBuilder();
        while (asciiSum > 0) {
            char ch = (char) (asciiSum % 128); // 使用128作为基数
            restoredString.insert(0, ch);
            asciiSum /= 128;
        }
        return restoredString.toString();
    }

    public static void main(String[] args) {

    }

}
