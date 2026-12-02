package com.dao.util;

import com.dingtalk.api.DefaultDingTalkClient;
import com.dingtalk.api.DingTalkClient;
import com.dingtalk.api.request.OapiRobotSendRequest;
import com.dingtalk.api.response.OapiRobotSendResponse;
import com.dao.common.log.RMSLogService;
import com.taobao.api.ApiException;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.codec.binary.Base64;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.util.CollectionUtils;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.io.UnsupportedEncodingException;
import java.net.URLEncoder;
import java.security.InvalidKeyException;
import java.security.NoSuchAlgorithmException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
public class DingTalkVehicleUtil {

    private RMSLogService rmsLogService;

    @Autowired
    void initLog(RMSLogService rmsLogService) {
        rmsLogService.setLog(log);
        this.rmsLogService = rmsLogService;
    }

    /**
     *
     * @param webhook
     * @param secret     安全设置 3选1【方式一，自定义关键词 】 【方式二，加签 ，创建机器人时选择加签 secret以SE开头】【方式三，IP地址（段）】
     * @param content    发送内容 注意带上关键词
     * @param isAtAll    通知所有人
     * @return
     */
    public static void sendMsg(String msgtype,String title,String webhook, String secret, String content, Boolean isAtAll,List<String> mobileList,List<String> userIdList) {
        try {
            //钉钉机器人地址（配置机器人的webhook）
            if (!StringUtils.isEmpty(secret)) {
                Long timestamp = System.currentTimeMillis();
                String sign = getSign(timestamp, secret);
                webhook = new StringBuilder(webhook)
                        .append("&timestamp=")
                        .append(timestamp)
                        .append("&sign=")
                        .append(sign)
                        .toString();
            }
            if(isAtAll!=null && !isAtAll && CollectionUtils.isEmpty(mobileList) && CollectionUtils.isEmpty(mobileList)){
                return;
            }
            //组装请求内容
            Map<String,Object> resultMap = buildReqStr(msgtype,title,content, isAtAll, mobileList,userIdList);
            //推送消息（http请求）
            postJsonData(webhook,resultMap);
        } catch (Exception e) {
//            logger.info("发送群通知异常 异常原因：{}", e.getStackTrace());
        }
    }


    /**
     * 组装请求报文
     * 发送消息类型 text
     *
     * @param content
     * @return
     */
    public static Map<String, Object> buildReqStr(String msgtype,String title,String content, Boolean isAtAll, List<String> mobileList,List<String> userIdList) {
        //通知人
        Map<String, Object> atMap = new HashMap<>();
        //1.是否通知所有人
        atMap.put("isAtAll", isAtAll);
        //2.通知具体人的手机号码列表
        atMap.put("atMobiles", mobileList);
        atMap.put("atUserIds", userIdList);
        Map<String, Object> resultMap = new HashMap();
        resultMap.put("msgtype", msgtype);
        resultMap.put("text", content);
        resultMap.put("at", atMap);
        resultMap.put("title", title);
        return resultMap;
    }

    /**
     *
     * 自定义机器人获取签名
     * 创建机器人时选择加签获取secret以xxxx开头
     *
     * @param timestamp
     * @return
     * @throws NoSuchAlgorithmException
     * @throws UnsupportedEncodingException
     * @throws InvalidKeyException
     */
    public static String getSign(Long timestamp, String secret) throws  UnsupportedEncodingException, InvalidKeyException, NoSuchAlgorithmException {
        String stringToSign = timestamp + "\n" + secret;
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(secret.getBytes("UTF-8"), "HmacSHA256"));
        byte[] signData = mac.doFinal(stringToSign.getBytes("UTF-8"));
        String sign = URLEncoder.encode(new String(Base64.encodeBase64(signData)), "UTF-8");
        return sign;
    }

    public static void postJsonData(String webhook, Map<String,Object> resultMap) throws ApiException {

//        // 1 创建Config实例并初始化。
//        Config authConfig = new Config();
//        authConfig.accessKeyId = "your accessKeyId";
//        authConfig.accessKeySecret = "your accessKeySecret";
//        authConfig.type = "access_key";
//        authConfig.endpoint = "your endpoint";
//        authConfig.regionId = "cn-hangzhou";
//
//        Client authClient = new Client(authConfig);
//
//        // 2 创建RuntimeObject实例并设置运行参数
//        RuntimeOptions runtime = new RuntimeOptions();
//
//        // 3 创建API请求并设置参数。
//        RecognizeBankCardAdvanceRequest request = new RecognizeBankCardAdvanceRequest();
//        InputStream inputStream = new FileInputStream("your file");
//        request.imageURLObject = inputStream;
//
//        // 4 发起请求并处理应答或异常。
//        RecognizeBankCardResponse authResponse = authClient.recognizeBankCardAdvance(request, runtime);


        String msgtype =(String)resultMap.get("msgtype");
        if(StringUtils.isEmpty(msgtype)) return;
        DingTalkClient client = new DefaultDingTalkClient(webhook);
        OapiRobotSendRequest request = new OapiRobotSendRequest();
        request.setMsgtype(msgtype);

        if("text".equals(msgtype)){
            OapiRobotSendRequest.Text text = new OapiRobotSendRequest.Text();
            text.setContent((String)resultMap.get("text"));
            request.setText(text);
        }else if("markdown".equals(msgtype)){
            OapiRobotSendRequest.Markdown markdown = new OapiRobotSendRequest.Markdown();
            markdown.setTitle((String)resultMap.get("title"));
            markdown.setText((String)resultMap.get("text"));
            request.setMarkdown(markdown);
        }else {
//            request.setMsgtype("link");
//            OapiVehicleSendRequest.Link link = new OapiVehicleSendRequest.Link();
//            link.setMessageUrl("https://www.dingtalk.com/");
//            link.setPicUrl("");
//            link.setTitle("时代的火车向前开");
//            link.setText("这个即将发布的新版本，创始人xx称它为红树林。而在此之前，每当面临重大升级，产品经理们都会取一个应景的代号，这一次，为什么是红树林");
//            request.setLink(link);
        }

        OapiRobotSendRequest.At at = new OapiRobotSendRequest.At();
        Boolean isAtAll = (Boolean) resultMap.get("isAtAll");
        if(null != isAtAll){
            if(isAtAll){
                at.setIsAtAll(true);
            }else{
                Map<String,Object> atMap= (Map<String, Object>) resultMap.get("at");
                at.setAtMobiles((List)atMap.get("atMobiles"));
                at.setAtUserIds((List)atMap.get("atUserIds"));
                at.setIsAtAll(false);
            }
        }
        request.setAt(at);

        OapiRobotSendResponse response = client.execute(request);
    }

//    public static void main(String[] args) {
//        String webhook =  "https://oapi.dingtalk.com/vehicle/send?access_token=35198e08e83c7db65f7c70af555bb1c43a1ae7eff4ee0de11db5ba2db2c42b7b";
//        String secret = "SEC7a683ec036b7f4dcf9703589bad711885ff26b8a2ba0599fbb5ae8e6c3f463ee";
//        String content = "hello";
//        List<String> mobileList = new ArrayList();
//        mobileList.add("18761715425");
//        mobileList.add("18761715425");
//        DingDingVehicleUtil.sendMsg(webhook,secret,content, false,mobileList,null);
//    }
}
