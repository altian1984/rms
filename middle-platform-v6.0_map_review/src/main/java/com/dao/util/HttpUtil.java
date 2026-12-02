package com.dao.util;

import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.dao.sso.constant.MqManageConstant;
import com.dao.sso.entity.MQPermissionEntity;
import org.apache.http.client.methods.CloseableHttpResponse;
import org.apache.http.client.methods.HttpDelete;
import org.apache.http.client.methods.HttpGet;
import org.apache.http.client.methods.HttpPut;
import org.apache.http.entity.StringEntity;
import org.apache.http.impl.client.CloseableHttpClient;
import org.apache.http.impl.client.HttpClients;
import org.apache.http.protocol.HTTP;
import org.apache.http.util.EntityUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.*;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestTemplate;

import java.util.Base64;
import java.util.HashMap;
import java.util.Map;

@Component
public class HttpUtil {

    @Autowired
    private MqManageConstant mqManageConstant;

    private static final String AUTHORIZATION = "Authorization";// 设置header的Basic Auth认证时的key
    private static Logger logger = LoggerFactory.getLogger(HttpUtil.class);

    /**
     * 获取mq上所有的vhost或者exchange
     * @return
     */
    public JSONArray getVhostsOrExchanges(String url, String vhost) {

        String requestUrl = "";

        if (url.equals(mqManageConstant.MQ_HOST_PORT + mqManageConstant.URL_VHOSTS)){
            requestUrl = url;
            return getArrayFromMq(requestUrl);
        }

        if (url.equals(mqManageConstant.MQ_HOST_PORT + mqManageConstant.URL_VHOST_EXCHANGES)){
            requestUrl = url.replace("vhost", zyVhost(vhost));
//            logger.info("vhost_exchanges url = " + requestUrl);
            return getVhostExchanges(requestUrl);
//            return getArrayFromMq(requestUrl);
        }

        return new JSONArray();// url不对返回空

    }

    /**
     * 获取某个 vhost 下的所有 exchange
     * @param url
     * @return
     */
    private JSONArray getVhostExchanges(String url) {

        JSONArray arrayExchanges = new JSONArray();

        try {
            CloseableHttpClient httpClient = HttpClients.createDefault();
            HttpGet get = new HttpGet(url);

            // 添加 Basic Auth 认证
            get.setHeader(AUTHORIZATION, getAuthorization());
            // 添加contentType
//            get.setHeader(HTTP.CONTENT_TYPE, "application/json");

            CloseableHttpResponse response = httpClient.execute(get);
            int statusCode = response.getStatusLine().getStatusCode();// 响应码

            if (statusCode == 200){
                arrayExchanges = JSONArray.parseArray(EntityUtils.toString(response.getEntity()));
            }

        }catch (Exception e){
            e.printStackTrace();
        }

        return arrayExchanges;
    }

    /**
     * 获取mq上所有用户
     * @return
     */
    public JSONArray getUsers(String url) {

        return getArrayFromMq(url);
    }

    /**
     * 获取某一用户的 basic 或者 topic 权限
     *
     * @param url
     * @param username
     * @return
     */
    public JSONArray getUserPermissions(String url, String username) {

        JSONArray arrayUserBasics = new JSONArray();

        try {
            String requestUrl = url.replace("mqUser", username);
            arrayUserBasics = getListInfo(requestUrl, arrayUserBasics);
        }catch (Exception e){
            e.printStackTrace();
        }

        return arrayUserBasics;
    }

    // 提取方法
    private JSONArray getArrayFromMq(String url) {
        JSONArray array = new JSONArray();

        try {
            array = getListInfo(url, array);
        }catch (Exception e){
            e.printStackTrace();
        }

        return array;
    }

    // 提取方法
    private JSONArray getListInfo(String url, JSONArray array) {
        HttpHeaders headers = new HttpHeaders();
        headers.setBasicAuth(mqManageConstant.MQ_USERNAME, mqManageConstant.MQ_PASSWORD);
        headers.setContentType(MediaType.APPLICATION_JSON);

        HttpEntity<?> entity = new HttpEntity<>(headers);
        RestTemplate restTemplate = new RestTemplate();
        HttpMethod method = HttpMethod.GET;

        ResponseEntity<String> response = restTemplate.exchange(url, method, entity, String.class);

        logger.info("从 MQ 获取数据集，返回状态码：" + response.getStatusCode().value());

        if (response.getStatusCode().value() == 200){
            String result = response.getBody();
            array = JSONArray.parseArray(result);
        }
        return array;
    }

    /**
     * 删除mq用户
     * @param url
     * @param username
     * @return
     */
    public boolean deleteMqUser(String url, String username){

        try {
            HttpHeaders headers = new HttpHeaders();
            headers.setBasicAuth(mqManageConstant.MQ_USERNAME, mqManageConstant.MQ_PASSWORD);
            headers.setContentType(MediaType.APPLICATION_JSON);

            Map<String, Object> map = new HashMap<>();
            map.put("username", username);
            HttpEntity<?> entity = new HttpEntity<>(map,headers);

            RestTemplate restTemplate = new RestTemplate();
            HttpMethod method = HttpMethod.DELETE;

            String requestUrl = url.replace("name", username);

//            logger.info("设置基本权限 url = " + requestUrl);
            ResponseEntity<String> response = restTemplate.exchange(requestUrl, method, entity, String.class);

            int statusCode = response.getStatusCode().value();// 响应码
            if (statusCode == 201 || statusCode == 204){
                return true;// 201和204均表示成功
            }else {
                return false;
            }

        }catch (Exception e){
            e.printStackTrace();
            return false;
        }
    }

    /**
     * 调用mq管理api添加mq用户并设置登录密码
     * @param url
     * @param username
     * @return
     */
    public boolean createMqUsers(String url, String username, String password){

        try {
            HttpHeaders headers = new HttpHeaders();
            headers.setBasicAuth(mqManageConstant.MQ_USERNAME, mqManageConstant.MQ_PASSWORD);
            headers.setContentType(MediaType.APPLICATION_JSON);

            Map<String, Object> map = new HashMap<>();
            map.put("password", password);
            map.put("tags",MqManageConstant.MQ_USER_TAGS_DEFAULT);
            HttpEntity<?> entity = new HttpEntity<>(map,headers);

            RestTemplate restTemplate = new RestTemplate();
            HttpMethod method = HttpMethod.PUT;

            String requestUrl = url.replace("name", username);

//            logger.info("设置基本权限 url = " + requestUrl);
            ResponseEntity<String> response = restTemplate.exchange(requestUrl, method, entity, String.class);

            int statusCode = response.getStatusCode().value();// 响应码
            if (statusCode == 201 || statusCode == 204){
                return true;// 201和204均表示成功
            }else {
                return false;
            }

        }catch (Exception e){
            e.printStackTrace();
            return false;
        }
    }

    /**
     * 修改mq用户密码
     * @param url
     * @param username
     * @param tags
     * @return
     */
    public boolean updateMqUserPassword(String url, String username, String password
    , String tags){

        try {
            HttpHeaders headers = new HttpHeaders();
            headers.setBasicAuth(mqManageConstant.MQ_USERNAME, mqManageConstant.MQ_PASSWORD);
            headers.setContentType(MediaType.APPLICATION_JSON);

            Map<String, Object> map = new HashMap<>();
            map.put("username", username);
            map.put("password", password);
            map.put("tags",tags);
            HttpEntity<?> entity = new HttpEntity<>(map,headers);

            RestTemplate restTemplate = new RestTemplate();
            HttpMethod method = HttpMethod.PUT;

            String requestUrl = url.replace("name", username);

            ResponseEntity<String> response = restTemplate.exchange(requestUrl, method, entity, String.class);

            int statusCode = response.getStatusCode().value();// 响应码
            if (statusCode == 201 || statusCode == 204){
                return true;// 201和204均表示成功
            }else {
                return false;
            }

        }catch (Exception e){
            e.printStackTrace();
            return false;
        }
    }

    /**
     * 清除用户的权限
     * @param url
     * @param permission
     * @return
     */
    public boolean clearPermission(String url, MQPermissionEntity permission) {

        try {

            String requestUrl = "";
            String username = permission.getUserName();
            String vhost = permission.getVhost();
            String exchange = "";

            if (url.equals(mqManageConstant.MQ_HOST_PORT + mqManageConstant.URL_BASIC_PERMISSION) && permission != null){
                requestUrl = url.replace("vhost", zyVhost(vhost)).replace("user", username);
            }

            if (url.equals(mqManageConstant.MQ_HOST_PORT + mqManageConstant.URL_TOPIC_PERMISSION) && permission != null){
                if (MqManageConstant.EXCHANGE_AMQ_DEFAULT.equals(permission.getExchange())
                        || StringUtils.isEmpty(permission.getExchange())){
                    exchange = MqManageConstant.EXCHANGE_AMQ_DEFAULT;
                }else{
                    exchange = permission.getExchange();
                }
                requestUrl = url.replace("vhost", zyVhost(permission.getVhost())).replace("user", permission.getUserName())
                + "/" + exchange;
            }
            CloseableHttpClient httpClient = HttpClients.createDefault();
            HttpDelete delete = new HttpDelete(requestUrl);

            // 添加 Basic Auth 认证
            delete.setHeader(AUTHORIZATION, getAuthorization());
            // 添加contentType
//            delete.setHeader(HTTP.CONTENT_TYPE, "application/json");

            CloseableHttpResponse response = httpClient.execute(delete);
            int statusCode = response.getStatusLine().getStatusCode();// 响应码

            if (statusCode == 201 || statusCode == 204){
                return true;// 201和204均表示成功
            }else {
                return false;
            }

        }catch (Exception e){
            e.printStackTrace();
            return false;
        }
    }

    /**
     * mq用户的基本权限或者topic权限设置
     * @param url
     * @param permission
     * @param user
     * @return
     */
    public boolean setPermission(String url, MQPermissionEntity permission, String user){

        try {

            Map<String, Object> map = new HashMap<>();
            String requestUrl = "";
            if (url.equals(mqManageConstant.MQ_HOST_PORT + mqManageConstant.URL_BASIC_PERMISSION) && permission != null){
                requestUrl = url.replace("vhost", zyVhost(permission.getVhost())).replace("user", user);
                map.put("configure", permission.getConfigure());
                map.put("write", permission.getWrite());
                map.put("read", permission.getRead());
            }

            if (url.equals(mqManageConstant.MQ_HOST_PORT + mqManageConstant.URL_TOPIC_PERMISSION) && permission != null){
                requestUrl = url.replace("vhost", zyVhost(permission.getVhost())).replace("user", user);
                if (MqManageConstant.EXCHANGE_AMQ_DEFAULT.equals(permission.getExchange())
                || StringUtils.isEmpty(permission.getExchange())){
                    map.put("exchange", "");
                }else{
                    map.put("exchange", permission.getExchange());
                }
                map.put("write", permission.getWrite());
                map.put("read", permission.getRead());
            }
            CloseableHttpClient httpClient = HttpClients.createDefault();
            HttpPut put = new HttpPut(requestUrl);

            // 添加 Basic Auth 认证
            put.setHeader(AUTHORIZATION, getAuthorization());
            // 添加contentType
            put.setHeader(HTTP.CONTENT_TYPE, "application/json");

            StringEntity stringEntity = new StringEntity(new JSONObject(map).toString());
            put.setEntity(stringEntity);

            CloseableHttpResponse response = httpClient.execute(put);
            int statusCode = response.getStatusLine().getStatusCode();// 响应码

            logger.info("设置权限 返回状态码为：" + statusCode);

            if (statusCode == 201 || statusCode == 204){
                return true;// 201和204均表示成功
            }else {
                return false;
            }

        }catch (Exception e){
            e.printStackTrace();
            return false;
        }

    }

    /**
     * 替换一个字符串中所有占位符为相对应的siteId
     * @param source 字符串源
     * @param strNew 替换的内容
     */
    public String replaceAllPlaceHolder(String source, String strNew){
        return source.replaceAll(MqManageConstant.site_PLACEHOLDER, strNew);
    }

    /**
     * 虚拟主机的转义都写到这里 （支持转义多个，后期有需要新的转义可以再继续追加）
     * @param source
     * @return
     */
    public String zyVhost(String source){
        return source.replaceAll("/", "%2F");
    }

    public String getAuthorization(){
        return  "Basic " + Base64.getUrlEncoder().encodeToString((mqManageConstant.MQ_USERNAME+":"+mqManageConstant.MQ_PASSWORD).getBytes());
    }


}
