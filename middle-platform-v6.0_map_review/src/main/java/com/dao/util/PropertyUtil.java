package com.dao.util;


import com.dao.common.log.RMSLogService;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.stereotype.Component;

import javax.annotation.PostConstruct;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.util.HashMap;
import java.util.Map;


/**
 * properties工具类
 *
 * @author wangrifeng
 */
@Data
@Slf4j
@Component
public class PropertyUtil
{

    String language;

    private static Map<String, String> map = new HashMap<String, String>();

    private RMSLogService rmsLogService;

    public PropertyUtil(){
        this.rmsLogService = new RMSLogService();
        this.rmsLogService.setLog(log);
    }

    public PropertyUtil(String language){
        this.rmsLogService = new RMSLogService();
        this.rmsLogService.setLog(log);
        this.language=language;
        init();
    }

    /**
     * 初始化
     */
    @PostConstruct
    public void init(){
        map.clear();
        load();
    }

    /**
     * 加载
     */
    public void load(){
        PathMatchingResourcePatternResolver loader = new PathMatchingResourcePatternResolver(
            PropertyUtil.class.getClassLoader());
        try
        {
            Resource resource = null;
            if("en-US".equals(language)){
                resource = loader.getResource("classpath:messages_en_US.properties");
            }else if ("zh-CN".equals(language)){
                resource = loader.getResource("classpath:messages_zh_CN.properties");
            }else {
                resource = loader.getResource("classpath:messages_zh_CN.properties");
            }
            if (resource != null)
            {
                InputStreamReader isr = null;
                try
                {
                    isr = new InputStreamReader(resource.getInputStream(), "UTF-8");
                    BufferedReader br = new BufferedReader(isr);
                    String str = null;
                    while ((str = br.readLine()) != null) {
                        String[] data = str.split("=");
                        map.put(data[0], data[1]);
                    }
                }
                finally
                {
                    if (isr != null)
                    {
                        isr.close();
                    }
                }
            }
        }
        catch (IOException e)
        {
            // TODO: handle exception
            rmsLogService.error(null,"LoadProperties error!", e);
        }
    }



    /**
     * 获取字符串配置项
     * 
     * @param key
     * @return
     */
    public static String getMessage(String key)
    {
        return map.get(key);
    }

    /**
     * 获取map
     * @return
     */
    public Map<String, String> getMap(){
        return map;
    }

}
