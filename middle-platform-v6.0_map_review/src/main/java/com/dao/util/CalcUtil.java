package com.dao.util;

import com.dao.dto.base.vda5050.ActionParameter;

import javax.script.ScriptEngine;
import javax.script.ScriptEngineManager;
import javax.script.ScriptException;
import java.lang.reflect.Field;
import java.util.*;

/**
 * @author Jie.Tan
 * @date 2024/11/15 13:46
 */
public class CalcUtil {

    public static final ScriptEngineManager engineManager = new ScriptEngineManager();

    public static final ScriptEngine jsEngine = engineManager.getEngineByName("js");

    public static Object runJsScript(String jsScript) {

        try {
            return jsEngine.eval(jsScript);
        } catch (ScriptException exception) {
            LogUtil.error(null, "执行js代码[{}], 发生异常[{}]", jsScript, LogUtil.getExceptionStackTrace(exception));
        }
        return null;
    }


    public static String substitute(String template, Map<String, String> values) {
        for (Map.Entry<String, String> entry : values.entrySet()) {
            String key = "${" + entry.getKey() + "}";
            template = template.replace(key, entry.getValue());
        }
        return template;
    }

    public static Map<String, String> getNamValMap(Object obj, boolean isSort) {
        Map<String, String> map = null;
        if(isSort) {
            map = new TreeMap<String, String>();
        }else{
            map = new HashMap<String, String>();
        }

        Field[] fieldArr = obj.getClass().getDeclaredFields();
        try {
            for (Field field : fieldArr) {
                field.setAccessible(true);
                if (field.get(obj) != null && !"".equals(field.get(obj).toString())) {
                    map.put(field.getName(), field.get(obj).toString());
                }
            }
        } catch (IllegalAccessException e) {
            LogUtil.error(null,"发生异常[{}], 详情[{}]", e.getMessage(), Arrays.toString(e.getStackTrace()));
        }
        return map;
    }

    public static Map<String, String> getActionParamMap(List<ActionParameter> actionParameters) {
        Map<String, String> map = new HashMap<String, String>();
        for (ActionParameter parameter: actionParameters) {
            if (parameter.getKey() != null) {
                map.put(parameter.getKey(), parameter.getValue());
            }
        }
        return map;
    }
}
