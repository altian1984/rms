package com.dao.resource.service;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.dao.config.LocalDateAdapter;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.lang.reflect.Type;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class RadomUtil {

    //TODO 写到配置文件
    final static String SALT = "wju&2*2hsk)Y";

    public final static String Dao = "Dao";

    /**
     * 普通的对象格式化
     */
    public final static Gson GSON = new Gson();

    public final static String AMQ_TOPIC = "amq.topic";

    /**
     * 将localDateTime转换为特定格式
     */
    public final static Gson DATE_GSON = new GsonBuilder().setPrettyPrinting().registerTypeAdapter(LocalDateTime.class, new LocalDateAdapter()).create();

    public static Map<Integer, List<RandomParam>> randomParamMap = new HashMap<>();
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


    public static Object toObject(byte[] bytes) {
        Object obj = null;
        try {
            ByteArrayInputStream bis = new ByteArrayInputStream(bytes);
            ObjectInputStream ois = new ObjectInputStream(bis);
            obj = ois.readObject();
            ois.close();
            bis.close();
        } catch (IOException ex) {
            ex.printStackTrace();
        } catch (ClassNotFoundException ex) {
            ex.printStackTrace();
        }
        return obj;
    }

    public static <T> T toObjectWithReflect(byte[] body, Type type) {
        if (body != null) {
            return GSON.fromJson(new String(body), type);
        } else {
            return null;
        }
    }

    public static List<RandomParam> getRandomParamList(){
        List<RandomParam> randomParamList = new ArrayList<>();
        randomParamList.add(new RandomParam("60", "66"));
        randomParamList.add(new RandomParam("84", "90"));
        randomParamList.add(new RandomParam("108", "114"));
        randomParamList.add(new RandomParam("132", "138"));
        randomParamList.add(new RandomParam("132", "138"));
        randomParamList.add(new RandomParam("156", "162"));
        randomParamList.add(new RandomParam("180", "186"));
        randomParamList.add(new RandomParam("204", "210"));
        randomParamList.add(new RandomParam("228", "234"));
        randomParamList.add(new RandomParam("23", "24"));


        randomParamList.add(new RandomParam("1", "2"));
        randomParamList.add(new RandomParam("229", "223"));
        randomParamList.add(new RandomParam("205", "199"));
        randomParamList.add(new RandomParam("181", "175"));
        randomParamList.add(new RandomParam("157", "151"));
        randomParamList.add(new RandomParam("133", "127"));
        randomParamList.add(new RandomParam("109", "103"));
        randomParamList.add(new RandomParam("85", "79"));
        randomParamList.add(new RandomParam("61", "55"));
        randomParamList.add(new RandomParam("37", "25"));
        randomParamList.add(new RandomParam("288", "253"));
        randomParamList.add(new RandomParam("48", "30"));
        return randomParamList;
    }

    public static void main(String[] args) {
        List<RandomParam> randomParamList = new ArrayList<>();
        randomParamList.add(new RandomParam("60", "66"));
        randomParamList.add(new RandomParam("84", "90"));
        randomParamList.add(new RandomParam("108", "114"));
        randomParamList.add(new RandomParam("132", "138"));
        randomParamList.add(new RandomParam("132", "138"));
        randomParamList.add(new RandomParam("156", "162"));
        randomParamList.add(new RandomParam("180", "186"));
        randomParamList.add(new RandomParam("204", "210"));
        randomParamList.add(new RandomParam("228", "234"));
        randomParamList.add(new RandomParam("23", "24"));


        randomParamList.add(new RandomParam("1", "2"));
        randomParamList.add(new RandomParam("229", "223"));
        randomParamList.add(new RandomParam("205", "199"));
        randomParamList.add(new RandomParam("181", "175"));
        randomParamList.add(new RandomParam("157", "151"));
        randomParamList.add(new RandomParam("133", "127"));
        randomParamList.add(new RandomParam("109", "103"));
        randomParamList.add(new RandomParam("85", "79"));
        randomParamList.add(new RandomParam("61", "55"));
        randomParamList.add(new RandomParam("37", "25"));
        randomParamList.add(new RandomParam("288", "253"));
        randomParamList.add(new RandomParam("48", "30"));

    }

}
