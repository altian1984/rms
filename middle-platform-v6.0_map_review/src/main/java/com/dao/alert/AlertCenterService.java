package com.dao.alert;

import com.dao.dto.base.vda5050.ActionState;
import com.dao.entity.action.ActionType;
import com.dao.entity.resource.ResourceGroup;
import com.dao.sso.entity.Site;
import com.dao.util.SpringUtil;
import com.dao.webhook.service.WebHookPushService;
import com.dao.dto.base.vda5050.OrderEdge;
import com.dao.dto.base.vda5050.OrderNode;
import com.dao.entity.error.ErrorLevel;
import com.dao.common.topic.DaoPubMonitorTopic;
import com.dao.message.MessagePub;
import com.dao.traffic.PathActionTask;
import com.dao.translate.MessageConstant;
import com.dao.vehicle.dto.VehicleInfoDTO;
import com.dao.vehicle.dto.VehicleWorkStatusDTO;
import com.dao.alert.entity.*;
import com.dao.alert.repository.AlertCenterRepository;
import com.dao.alert.repository.BroadCastChannelRepository;
import com.dao.alert.repository.BroadCastSubscriptionRepository;
import com.dao.common.PageResponseData;
import com.dao.common.SpringDataPageable;
import com.dao.common.log.RMSLogService;
import com.dao.entity.vehicle.VehicleInfo;
import com.dao.interceptor.UserThreadLocalManager;
import com.dao.memory.CommonSiteMemory;
import com.dao.memory.CommonSiteMemoryManager;
import com.dao.sso.service.MainAppService;
import com.dao.sso.service.SiteService;
import com.dao.template.entity.TemplateConstant;
import com.dao.template.service.FormTemplateService;
import com.dao.translate.I18nService;
import com.dao.util.DateUtil;
import com.dao.util.DingTalkVehicleUtil;
import com.dao.util.Util;
import com.dao.vehicle.service.VehicleService;
import com.sun.mail.util.MailSSLSocketFactory;
import lombok.extern.slf4j.Slf4j;
import org.bson.types.ObjectId;
import org.slf4j.helpers.FormattingTuple;
import org.slf4j.helpers.MessageFormatter;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.DefaultResourceLoader;
import org.springframework.core.io.Resource;
import org.springframework.core.io.ResourceLoader;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import javax.activation.DataHandler;
import javax.mail.*;
import javax.mail.internet.InternetAddress;
import javax.mail.internet.MimeBodyPart;
import javax.mail.internet.MimeMessage;
import javax.mail.internet.MimeMultipart;
import java.io.IOException;
import java.io.UnsupportedEncodingException;
import java.net.URL;
import java.security.GeneralSecurityException;
import java.text.SimpleDateFormat;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.*;
import java.util.stream.Collectors;

@Service
@Slf4j
public class AlertCenterService {

    @Autowired
    private CommonSiteMemoryManager commonSiteMemoryManager;

    @Autowired
    private BroadCastChannelRepository broadCastChannelRepository;

    @Autowired
    private AlertCenterRepository alertCenterRepository;

    @Autowired
    private BroadCastSubscriptionRepository broadCastSubscriptionRepository;

//    @Autowired
//    private SsoService ssoService;

    @Autowired
    private MongoTemplate mongoTemplate;

    @Autowired
    private SiteService siteService;

    @Autowired
    private FormTemplateService formTemplateService;

    @Autowired
    private I18nService i18nService;

    @Autowired
    private AlertCenterEmailService alertCenterEmailService;

    @Autowired
    private MainAppService mainAppService;

    @Autowired
    private VehicleService vehicleService;

//    @Value("${email.userName}")
//    private String emailUserName;
//
//    @Value("${email.password}")
//    private String emailPassword;
//
//    @Value("${email.protocol}")
//    private String emailProtocol;
//
//    @Value("${email.smtp.host}")
//    private String smtpHost;
//
//    @Value("${email.smtp.port}")
//    private String smtpPort;
//
//    @Value("${email.smtp.auth}")
//    private String smtpAuth;

    private RMSLogService rmsLogService;


    @Autowired
    private void inLogService(RMSLogService rmsLogService){
        rmsLogService.setLog(log);
        this.rmsLogService = rmsLogService;
    }

    @Autowired
    private MessagePub messagePub;

    @Autowired
    private WebHookPushService webHookPushService;


    private static String fullTitle = "wcs.alertCenterDingTalk.title.full";
    private static String incrementTitle = "wcs.alertCenterDingTalk.title.increment";
    private static String alertCount = "wcs.alertCenterDingTalk.alertCount";
    private static String vehicleAlert = "wcs.alertCenterDingTalk.alertType.vehicleAlert";
    private static String taskAlert = "wcs.alertCenterDingTalk.alertType.taskAlert";
    private static String vehicle = "wcs.alertCenterDingTalk.vehicle";
    private static String vehicleType = "wcs.alertCenterDingTalk.vehicleType";
    private static String task = "wcs.alertCenterDingTalk.task";
    private static String updateTime = "wcs.alertCenterDingTalk.updateTime";
    private static String cell = "wcs.alertCenterDingTalk.cell";
    private static String detail = "wcs.alertCenterDingTalk.detail";
    private static String advice = "wcs.alertCenterDingTalk.advice";

    private static List<String> EMAIL_I18N_KEY_LIST = new ArrayList<>(Arrays.asList(fullTitle, incrementTitle, alertCount,
            vehicleAlert,taskAlert,vehicle,vehicleType,task,updateTime,cell,detail,advice));

    /**
     * 获取邮件的MimeMessage
     *
     * @return
     */
    private MimeMessage getMimeMessage(Integer siteId) {

        String emailUserName = formTemplateService.getParamValue(siteId, "All", "broadCast_email_userName", "No_reply@mushiny.com");
        String emailPassword = formTemplateService.getParamValue(siteId, "All", "broadCast_email_password", "33wogdhlkcdszwl8");
        String emailProtocol = formTemplateService.getParamValue(siteId, "All", "broadCast_email_protocol", "smtp");
        String smtpHost = formTemplateService.getParamValue(siteId, "All", "broadCast_email_smtp_host", "smtp.exmail.qq.com");
        String smtpPort = formTemplateService.getParamValue(siteId, "All", "broadCast_email_smtp_port", "465");
        String smtpAuth = formTemplateService.getParamValue(siteId, "All", "broadCast_email_smtp_auth", "true");
        Properties prop = new Properties();
        //协议
        prop.setProperty("mail.transport.protocol", emailProtocol);
        //服务器
        prop.setProperty("mail.smtp.host", smtpHost);
        //端口
        prop.setProperty("mail.smtp.port", smtpPort);
        //使用smtp身份验证
        prop.setProperty("mail.smtp.auth", smtpAuth);
        //使用SSL，企业邮箱必需！
        //开启安全协议
        MailSSLSocketFactory sf = null;
        try {
            sf = new MailSSLSocketFactory();
            sf.setTrustAllHosts(true);
        } catch (GeneralSecurityException e1) {
            e1.printStackTrace();
        }
        prop.put("mail.smtp.ssl.enable", "true");
        prop.put("mail.smtp.ssl.socketFactory", sf);
        //获取Session对象
        Session s = Session.getDefaultInstance(prop, new Authenticator() {
            //此访求返回用户和密码的对象
            @Override
            protected PasswordAuthentication getPasswordAuthentication() {
                PasswordAuthentication pa = new PasswordAuthentication(emailUserName, emailPassword);
                return pa;
            }
        });
        //设置session的调试模式，发布时取消
        s.setDebug(false);

        MimeMessage mimeMessage = new MimeMessage(s);
        try {
            mimeMessage.setFrom(new InternetAddress(emailUserName, emailUserName));
//            mimeMessage.setFrom(new InternetAddress(emailUserName, emailPassword));
        }catch (UnsupportedEncodingException | MessagingException e){
            rmsLogService.error(null, e, "设置邮件发送方时发生错误");
        }
        return mimeMessage;
    }

    /**
     * 发送问题提醒邮件
     * @param siteId
     * @param title
     * @param content
     */
    public void sendAlertCenterEmail(Integer siteId,String title,String content,String receiver,String attachmentData){
        if(StringUtils.isEmpty(receiver)) return;
        rmsLogService.info(siteId,"准备发送AlertCenterEmail,收件人:[{}]",receiver);
        this.doSendAlertCenterEmail(receiver,title,content,siteId,attachmentData);
    }

    /**
     * 发送问题提醒邮件
     * @param receiver
     * @param title
     * @param content
     */
    private void doSendAlertCenterEmail(String receiver, String title, String content, Integer siteId,String attachmentData){
        rmsLogService.info(siteId,"准备发送AlertCenterEmail");
        try {
            MimeMessage mimeMessage = this.getMimeMessage(siteId);
            mimeMessage.addRecipient(Message.RecipientType.TO, new InternetAddress(receiver));
            //设置主题
            mimeMessage.setSubject(title);
            mimeMessage.setSentDate(new Date());
            // MiniMultipart类是一个容器类，包含MimeBodyPart类型的对象
            Multipart mainPart = new MimeMultipart();
            // 创建一个包含HTML内容的MimeBodyPart
            BodyPart html = new MimeBodyPart();
            // 设置HTML内容
            if(!StringUtils.isEmpty(attachmentData)){
                //从html中替换 img src内容 如果系统设置了自己logo 则替换 否则取系统自带logo
                String newContent=content.replace("cid:MushinyLogo",attachmentData);
                html.setContent(newContent, "text/html; charset=utf-8");
                mainPart.addBodyPart(html);
            }else {
                html.setContent(content, "text/html; charset=utf-8");
                mainPart.addBodyPart(html);
                // 读取图片
                MimeBodyPart image = new MimeBodyPart();
                String imageName = "classpath:MushinyLogo.png";
                Resource resource;
                DataHandler dh=null;
                URL url=null;
                try {
                    ResourceLoader resourceLoader = new DefaultResourceLoader();
                    resource=resourceLoader.getResource(imageName);
                    url = resource.getURL();
                    dh = new DataHandler(url);
                } catch (IOException e) {
                    rmsLogService.error(siteId,e,"发送AlertCenterEmail邮件读取图片出错,错误信息{}",e.getMessage());
                    e.printStackTrace();
                }
                // 将图片数据添加到"节点"
                image.setDataHandler(dh);
                // 为"节点"设置一个唯一编号（在文本"节点"将引用该ID）
                image.setContentID("MushinyLogo");
                mainPart.addBodyPart(image);
            }
            //设置关联关系
            ((MimeMultipart) mainPart).setSubType("related");
            //设置内容
            mimeMessage.setContent(mainPart);
            mimeMessage.saveChanges();
            //发送
            Transport.send(mimeMessage);

            rmsLogService.info(siteId,"成功发送了AlertCenterEmail邮件,收件人:{},邮件标题:{}",receiver,title);
        } catch (Exception e) {
            rmsLogService.error(siteId,e,"发送AlertCenterEmail邮件出错,收件人:{},邮件标题:{},错误信息{}",receiver,title,e.getMessage());
        }
    }

    /**
     * 推送订阅的警报信息到钉钉
     * @param broadCastChannel
     * @param alertCenterList
     */
    public void doSendDingTaskMsg(BroadCastChannel broadCastChannel, List<AlertCenter> alertCenterList, String url){
        String languageType = broadCastChannel.getLanguageType();
        Map<String, String> i18Values = i18nService.batchGetValueFromI18N(EMAIL_I18N_KEY_LIST, languageType);


        alertCenterList.forEach(alertCenter->{
            if (alertCenter.getVehicleType() != null){
                String translate = vehicleService.getVehicleTypeTranslate(alertCenter.getSiteId(), alertCenter.getVehicleType());
                alertCenter.setVehicleTypeName(translate);
            }
        });

        String webhook = broadCastChannel.getWebhook();
        String secret = broadCastChannel.getSign();
        Site site = siteService.querySiteBySiteId(broadCastChannel.getSiteId());
        String siteName = "";
        if (site !=null){
            siteName = site.getSiteName();
        }
        String title;
        StringBuilder content;
        if(BroadCastType.Full.equals(broadCastChannel.getBroadCastType())){
            title = i18Values.get(fullTitle)+"&nbsp;";
        }else{
            title = i18Values.get(incrementTitle)+"&nbsp;";
        }
        SimpleDateFormat sdf = new SimpleDateFormat("HH:mm:ss");
        Date triggerDate = new Date(broadCastChannel.getTriggerTime());
        String triggerTime  = sdf.format(triggerDate);
        Date nowDate = new Date();
        String nowTime = sdf.format(nowDate);
        if(broadCastChannel.getTriggerTime()!=0){
            title = "**" + title + triggerTime + "~" + nowTime + "**";
        }else {
            title = "**" + title + nowTime + "**";
        }
        if(!CollectionUtils.isEmpty(alertCenterList)){
            //todo 调整发送内容格式
            //目前测出markdown类型格式处理 \n等需要两个
            content = new StringBuilder("  ####  " + title);
            content.append("\n\n Site: ").append(siteName).append("(").append(broadCastChannel.getSiteId()).append(")");
            content.append("\n\n [http://").append(url).append("](http://").append(url).append(")");
            content.append("\n\n").append(i18Values.get(alertCount)).append(": ").append(alertCenterList.size()).append("\n\n");
            content.append("\n\n--------------------------------------");

            for (AlertCenter alertCenter : alertCenterList) {
                String alertType = "";
                if(AlertType.VEHICLE_ALERT.equals(alertCenter.getAlertType())){
                    alertType = i18Values.get(vehicleAlert);
                }else if(AlertType.TASK_ALERT.equals(alertCenter.getAlertType())){
                    alertType = i18Values.get(taskAlert);
                }
                content.append("\n\n&nbsp;#").append(alertCenterList.indexOf(alertCenter) + 1).append("-------------------").append(alertType).append("--------------------");
                if(null!=alertCenter.getVehicleCode()){
                    content.append("\n\n- ").append(i18Values.get(vehicle)).append(": ").append(alertCenter.getVehicleCode());
                }
                if(null!=alertCenter.getAlertType()){
                    content.append("\n\n- ").append(i18Values.get(vehicleType)).append(": ").append(alertCenter.getVehicleTypeName());
                }
                if(null!=alertCenter.getTaskId()){
                    content.append("\n\n- ").append(i18Values.get(task)).append(": ").append(alertCenter.getTaskId());
                }
                if(null!=alertCenter.getUpdateTime()){
                    String formatTime = DateUtil.format(alertCenter.getUpdateTime(), DateUtil.NORMAL_DATE_TIME_PATTERN);
                    content.append("\n\n- ").append(i18Values.get(updateTime)).append(": ").append(formatTime);
                }
                content.append("\n\n--------------------------------------");
                List<AlertDetail> detailList = new ArrayList();
                detailList.addAll(alertCenter.getAlertDetailMap().values());
                List<AlertItem> itemList = new ArrayList<>();
                detailList.forEach(item->{
                    itemList.addAll( item.getAlertItemMap().values());
                });
                List<String> keys = new ArrayList<>();
                itemList.forEach(x->{
                    keys.add(x.getAlertNameI18NKey());
                    keys.add(x.getAlertContentI18NKey());
                    keys.add(x.getAlertAdviceI18NKey());
                    Map<String, String> valueMap = i18nService.batchGetValueFromI18N(keys, languageType);
                    content.append("\n\n\n\n&nbsp;&nbsp;").append(itemList.indexOf(x) + 1).append(") ").append(valueMap.get(x.getAlertNameI18NKey())).append("(").append(x.getAlertCode()).append(")");
                    content.append("\n\n&nbsp;&nbsp;**-** ").append(i18Values.get(cell)).append(": ").append(null==x.getCellId()? "" : x.getCellId());
                    if(!StringUtils.isEmpty(valueMap.get(x.getAlertContentI18NKey()))){
                        FormattingTuple ft = MessageFormatter.arrayFormat(valueMap.get(x.getAlertContentI18NKey()), x.getArguments());
                        content.append("\n\n&nbsp;&nbsp;**-** ").append(i18Values.get(detail)).append(": ").append(ft.getMessage());
                    }else{
                        content.append("\n\n&nbsp;&nbsp;**-** ").append(i18Values.get(detail)).append(": ").append(x.getAlertContentI18NKey());
                    }
                    if(!StringUtils.isEmpty(valueMap.get(x.getAlertAdviceI18NKey()))){
                        content.append("\n\n&nbsp;&nbsp;**-** ").append(i18Values.get(advice)).append(": ").append(valueMap.get(x.getAlertAdviceI18NKey()));
                    }else{
                        if(!StringUtils.isEmpty(x.getAlertAdviceI18NKey())){
                            content.append("\n\n&nbsp;&nbsp;**-** ").append(i18Values.get(advice)).append(": ").append(x.getAlertAdviceI18NKey());
                        }
                    }
                    content.append("\n\n  --------------------------------------");
                });
            }
        }else{
            content = new StringBuilder("  ####  " + title).append("\n\n 系统健康，无告警信息！");
        }
        DingTalkVehicleUtil.sendMsg("markdown",title,webhook,secret, content.toString(),null,null,null);
    }

    /**
     * 更新 小车错误到 告警中心
     */
    public void recordAlertCenter(boolean needSave,AlertType alertType, ErrorLevel level, String chargerId, String taskId, String vehicleCode, String vehicleType,String vehicleModel, Integer siteId, String errorCode, String errorName, String errorContent, AlertItemType alertItemType, Object... arguments){
        //1,2 等级的不计入内存
        if(level == null || level.equals(ErrorLevel.INFO)) return;
        if(alertType == null) return;
        CommonSiteMemory commonSiteMemory= commonSiteMemoryManager.getSiteMemory(siteId);
        AlertCenter alertCenter = commonSiteMemory.getAlertCenter(alertType,vehicleCode,taskId,vehicleType);

        VehicleInfo vehicleInfo = commonSiteMemory.getVehicleInfoByVehicleCode(vehicleCode,vehicleModel);
        if(vehicleInfo == null){
            return;
        }
        String locationId = vehicleInfo.getCurrentLocationId();
        String key = "";
        //区分是 小车异常 还是任务异常 保存detail的key不同
        if (AlertType.TASK_ALERT.equals(alertType)){ key= taskId; }
        if (AlertType.VEHICLE_ALERT.equals(alertType)){ key= vehicleInfo.getVehicleType() + "_" + vehicleCode; }
        if (AlertType.CHARGER_ALERT.equals(alertType)){ key = chargerId; }
        AlertItemLevel  alertItemLevel = null;
        if(level.equals(ErrorLevel.WARN)){alertItemLevel = AlertItemLevel.WARN;}
        if(level.equals(ErrorLevel.ERROR)){alertItemLevel = AlertItemLevel.ERROR;}
        AlertItem alertItem = null;
        if(alertCenter != null){
            Map<String, AlertDetail> detailMap = alertCenter.getAlertDetailMap();
//            boolean hasAlertDetail = false;
            if(!CollectionUtils.isEmpty(detailMap)){
                AlertDetail detail = detailMap.get(key);
                if(detail!=null){
//                    hasAlertDetail = true;
                    Map<String, AlertItem> itemMap =detail.getAlertItemMap();
                    if(!CollectionUtils.isEmpty(itemMap)){
                        alertItem = itemMap.get(errorCode +"_"+ alertItemLevel +"_"+ locationId);
                    }
                }
            }
//            alertItem = alertCenter.getAlertDetailMap().get(key).getAlertItemMap().get(errorCode);
            //3,4等级的错误如果有记录则 判断如果记录到第五次则生成新的 error级别的 告警记录
            if(alertItem != null){
                String alertCount = alertItem.getAlertCount();
                AlertDetail detail = detailMap.get(key);
                Integer intCount =Integer.parseInt(alertCount);
                intCount+=1;
                //todo  3,4升5 是替换还是新增？
                if(level.equals(ErrorLevel.WARN)){
                    if(intCount >= 5){
                        if(intCount == 5){
                            alertItem.setAlertCount(intCount.toString());
                            alertItem.setUpdateTime(LocalDateTime.now());

                            alertItem.setAlertItemLevel(AlertItemLevel.ERROR);
                            alertCenter.setNeedReport(true);

                            VehicleWorkStatusDTO vehicleWorkStatusDTO = commonSiteMemory.getVehicleWorkStatus(vehicleCode,vehicleModel);
                            if(vehicleWorkStatusDTO!=null){
                                vehicleWorkStatusDTO.setAlertItemLevel(AlertItemLevel.ERROR);
                            }
                            //从warn变成error 推一次消息
                            this.pushAlertToMonitor(siteId,true,alertCenter);
                            //通过webHook推送信息给别人
                            webHookPushService.pushAlertCenter(alertItem,alertCenter);
//                            AlertItem errorAlertItem = new AlertItem();
//                            errorAlertItem.setAlertItemType(alertItemType);
//                            errorAlertItem.setAlertItemLevel(AlertItemLevel.ERROR);
//                            errorAlertItem.setAlertCode(errorCode);
//                            errorAlertItem.setAlertNameI18NKey(errorName);
//                            errorAlertItem.setAlertContentI18NKey(errorContent);
//                            errorAlertItem.setAlertCount("1");
//                            errorAlertItem.setLocationId(locationId);
//                            errorAlertItem.setArguments(arguments);
//                            errorAlertItem.setCreateTime(LocalDateTime.now());
//                            detail.getAlertItemMap().put(errorCode+"_"+AlertItemLevel.ERROR+"_"+locationId,errorAlertItem);
//                            alertCenter=commonSiteMemory.saveAlertCenterDetail(alertType,vehicleCode,vehicleModel,taskId,detail);
                        }else{
                            alertItem.setAlertCount(intCount.toString());
                            alertItem.setUpdateTime(LocalDateTime.now());
//                            AlertItem oldAlertItem=detail.getAlertItemMap().get(errorCode+"_"+AlertItemLevel.ERROR+"_"+locationId);
//                            Integer count=Integer.parseInt(oldAlertItem.getAlertCount())+1;
//                            oldAlertItem.setAlertCount(count.toString());
//                            oldAlertItem.setUpdateTime(LocalDateTime.now());
                        }
                    }else{
                        alertItem.setAlertCount(intCount.toString());
                        alertItem.setUpdateTime(LocalDateTime.now());
                    }
                }
                if(level.equals(ErrorLevel.ERROR)){
                    alertItem.setAlertCount(intCount.toString());
                    alertItem.setUpdateTime(LocalDateTime.now());
                }
            }else{
                //如果没有当前的记录
                AlertDetail detail;
                detail = createAlertDetail(null, taskId, vehicleCode, errorCode, errorName, errorContent, locationId,alertItemLevel, alertItemType,arguments);
                alertCenter=commonSiteMemory.saveAlertCenterDetail(alertType,chargerId,vehicleCode,vehicleModel,taskId,detail);
                //重复记录就不弹框
                if(level.equals(ErrorLevel.ERROR)){
                    this.pushAlertToMonitor(siteId,true,alertCenter);
                    //通过webHook推送信息给别人
                    webHookPushService.pushAlertCenter(new ArrayList<>(detail.getAlertItemMap().values()).get(0),alertCenter);
                }
            }
            if(needSave){
                alertCenterRepository.save(alertCenter);
            }
        }else{
            AlertDetail detail=createAlertDetail(null,taskId,vehicleCode,errorCode,errorName, errorContent,locationId,alertItemLevel,alertItemType,arguments);
            alertCenter=commonSiteMemory.saveAlertCenterDetail(alertType,chargerId,vehicleCode,vehicleModel,taskId,detail);
            if(needSave){
                alertCenterRepository.save(alertCenter);
            }
            if(level.equals(ErrorLevel.ERROR)){
                this.pushAlertToMonitor(siteId,true,alertCenter);
                //通过webHook推送信息给别人
                webHookPushService.pushAlertCenter(new ArrayList<>(detail.getAlertItemMap().values()).get(0),alertCenter);
            }
        }
    }

    /**
     * 更新 小车错误到 告警中心
     */
    public void recordAlertCenter(AlertType alertType, ErrorLevel level, String chargerId, String taskId, String vehicleCode, String vehicleType,String vehicleModel, Integer siteId, String errorCode, String errorName, String errorContent, AlertItemType alertItemType, Object... arguments){
        recordAlertCenter(true,alertType,level,chargerId,taskId,vehicleCode,vehicleType,vehicleModel,siteId,errorCode,errorName,errorContent,alertItemType,arguments);
    }

    public void saveAlertCenter(AlertCenter alertCenter){
        alertCenterRepository.save(alertCenter);
    }

    public AlertItem createAlertItem(String errorCode, String errorName, String errorContent,Integer cellId,String locationId, AlertItemLevel alertItemLevel,AlertItemType alertItemType,Object... arguments){
        AlertItem alertItem = new AlertItem();
        alertItem.setAlertItemType(alertItemType);
        alertItem.setAlertItemLevel(alertItemLevel);
        alertItem.setAlertCode(errorCode);
        alertItem.setAlertNameI18NKey(errorName);
        alertItem.setAlertContentI18NKey(errorContent);
        alertItem.setArguments(arguments);
        alertItem.setAlertCount("1");
        alertItem.setCellId(cellId);
        alertItem.setLocationId(locationId);
        alertItem.setCreateTime(LocalDateTime.now());
        return alertItem;
    }

    /**
     * 创建alertDetail
     */
    public AlertDetail createAlertDetail(AlertDetail alertDetail,String taskId,String vehicleCode,String errorCode, String errorName, String errorContent,String locationId, AlertItemLevel alertItemLevel,AlertItemType alertItemType,Object... arguments){
        AlertItem alertItem = new AlertItem();
        alertItem.setAlertItemType(alertItemType);
        alertItem.setAlertItemLevel(alertItemLevel);
        alertItem.setAlertCode(errorCode);
        alertItem.setAlertNameI18NKey(errorName);
        alertItem.setAlertContentI18NKey(errorContent);
        alertItem.setArguments(arguments);
        alertItem.setAlertCount("1");
        alertItem.setLocationId(locationId);
        alertItem.setCreateTime(LocalDateTime.now());
        Map<String,AlertItem> alertItemMap = new HashMap<>();
        alertItemMap.put(errorCode +"_"+alertItemLevel+"_"+ locationId,alertItem);
        if(alertDetail==null){
            alertDetail=new AlertDetail();
        }
        alertDetail.setAlertItemMap(alertItemMap);
        alertDetail.setVehicleCode(vehicleCode);
        alertDetail.setTaskId(taskId);
        return alertDetail;
    }

    /**
     * 根据key类型获取对应的alertType
     * @param key
     * @return
     */
    public AlertType switchAlertType(String key){
        AlertType alertType = null;
        switch (key){
            case "platform.errorNotification.title.vehicle.lowBattery":
            case "platform.errorNotification.title.vehicle.vehicleOffline":
            case "platform.errorNotification.title.vehicle.vehicleOfflineInTask":
            case "platform.errorNotification.title.vehicle.vehicleError":
                alertType = AlertType.VEHICLE_ALERT;
                break;
            case "platform.errorNotification.title.task.taskError":
            case "platform.errorNotification.title.task.taskFailInPipeLine":
            case "platform.errorNotification.title.task.taskSendFail":
                alertType = AlertType.TASK_ALERT;
                break;
        }
        return alertType;
    }




    /**
     * 保存 广播频道配置信息
     * @param broadCastChannel
     * @return
     */
    public BroadCastChannel saveOrUpdateBroadCastChannel(BroadCastChannel broadCastChannel){
        if(broadCastChannel == null) return null;
        if (!StringUtils.isEmpty(broadCastChannel.getId())){
            broadCastChannel.setUpdateTime(LocalDateTime.now());
        }else{
            broadCastChannel.setCreateTime(LocalDateTime.now());
        }
        return broadCastChannelRepository.save(broadCastChannel);
    }

    /**
     * 获取广播频道配置信息
     */
    public List<BroadCastChannel> getBroadCastChannel(Integer siteId){
        return broadCastChannelRepository.findAllBySiteId(siteId);
    }

    /**
     * 删除广播频道配置信息
     */
    public void deleteBroadCastChannel(List<String> ids){
        broadCastChannelRepository.deleteByIdIn(ids);
    }


    /**
     * 删除广播频道配置信息
     */
    public List<BroadCastSubscription> getChannelSubscriptionByChannelIds(List<String> ids){
        return broadCastSubscriptionRepository.findAllByBroadCastIdIn(ids);
    }


    /**
     * 获取需要推送的信息  同时匹配 广播频道 和 订阅推送
     */
    public List<AlertCenter> getBoardCastAlertCenterList(Integer siteId,BroadCastChannel broadCastChannel){
        CommonSiteMemory commonSiteMemory =commonSiteMemoryManager.getSiteMemory(siteId);
        Map<String, AlertCenter> alertCenterMap = commonSiteMemory.getAlertCenterMap();
        if(CollectionUtils.isEmpty(alertCenterMap)) return null;
        List<AlertCenter> alertCenterList = new ArrayList<>();
        //先筛选出需要推送的告警记录（item中 存在error级别的记录）
        List<AlertCenter>  needPushList = alertCenterMap.values().stream().filter(AlertCenter::getNeedReport).collect(Collectors.toList());
        BroadCastTiming broadCastTiming = broadCastChannel.getBroadCastTiming();
        if(CollectionUtils.isEmpty(needPushList)) return null;
        if(BroadCastType.Full.equals(broadCastChannel.getBroadCastType())){
            //全量推送 如果是延迟推送则 筛选 当前时间超过创建时间 延迟时间的记录
            if(BroadCastTiming.Delay.equals(broadCastTiming)){
                alertCenterList = needPushList.stream().filter(item->System.currentTimeMillis()-item.getCreateTime().atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()>=broadCastChannel.getTimeOut()*1000).collect(Collectors.toList());
                alertCenterList = formatItems(alertCenterList,true,broadCastChannel);
            }else if(BroadCastTiming.Immediately.equals(broadCastTiming)){
                alertCenterList = formatItems(needPushList,true,broadCastChannel);
            }
        }else if(BroadCastType.Increment.equals(broadCastChannel.getBroadCastType())){
            long cycleTime = broadCastChannel.getCycle()*1000;
            //增量 筛选没有记录当前频道推送的数据，如果延迟推送则增加延迟时间判断
            if(BroadCastTiming.Delay.equals(broadCastTiming)){
                alertCenterList = needPushList.stream().filter(item->formatDelayItems(item,broadCastChannel)).sorted(Comparator.comparing(AlertCenter::getVehicleCode)).collect(Collectors.toList());
            }else if(BroadCastTiming.Immediately.equals(broadCastTiming)){
                alertCenterList = needPushList.stream().filter(item->formatImmediatelyItems(item,broadCastChannel.getId())).sorted(Comparator.comparing(AlertCenter::getVehicleCode)).collect(Collectors.toList());
            }
        }
        return alertCenterList;
    }

    /**
     * 筛选 增量推送 且延时的告警信息
     * @param alertCenter
     * @param broadCastChannel
     * @return
     */
    public Boolean formatDelayItems(AlertCenter alertCenter,BroadCastChannel broadCastChannel){
        List<AlertItem> alertItems = new ArrayList<>();
        Boolean needPush = false;
        if(!CollectionUtils.isEmpty(alertCenter.getAlertDetailMap())){
            List<AlertDetail> alertDetails = new ArrayList<>(alertCenter.getAlertDetailMap().values());
            if(!CollectionUtils.isEmpty(alertDetails)){
                alertDetails.forEach(item->{
                    if(!CollectionUtils.isEmpty(item.getAlertItemMap().values())){
                        alertItems.addAll(item.getAlertItemMap().values());
                    }
                });
            }
        }
        long pushTime = 0;
        if(!CollectionUtils.isEmpty(alertCenter.getPushTimeMap())){
            if(alertCenter.getPushTimeMap().get(broadCastChannel.getId())!=null){
                pushTime = alertCenter.getPushTimeMap().get(broadCastChannel.getId());
            }
        }

        long timeOut = broadCastChannel.getTimeOut() * 1000;
        long nowTime = System.currentTimeMillis();
        if(!CollectionUtils.isEmpty(alertItems)){
            for (AlertItem item : alertItems) {
                long createTime = item.getCreateTime().atZone(ZoneId.systemDefault()).toInstant().toEpochMilli();
                if(nowTime - createTime >=timeOut){
                    if(pushTime == 0){
                        item.setIsPush(true);
                        needPush = true;
                    }else if(pushTime < createTime){
                        item.setIsPush(true);
                        needPush = true;
                    }else{
                        item.setIsPush(false);
                    }
                }else {
                    item.setIsPush(false);
                }
            }
        }
        return needPush;
    }

    /**
     * 筛选 增量推送 及时推送的告警信息
     * @param alertCenter
     * @param broadCastId
     * @return
     */
    public Boolean formatImmediatelyItems(AlertCenter alertCenter,String broadCastId){
        List<AlertItem> alertItems = new ArrayList<>();
        LocalDateTime pushTime = null;
        Boolean needPush = false;
        if(!CollectionUtils.isEmpty(alertCenter.getPushTimeMap())){
            if(alertCenter.getPushTimeMap().get(broadCastId)!=null){
                long triggerTime = alertCenter.getPushTimeMap().get(broadCastId);
                Instant instant = Instant.ofEpochMilli(triggerTime);
                ZoneId zone = ZoneId.systemDefault();
                pushTime = LocalDateTime.ofInstant(instant, zone);
            }
        }
        if(!CollectionUtils.isEmpty(alertCenter.getAlertDetailMap())){
            List<AlertDetail> alertDetails = new ArrayList<>(alertCenter.getAlertDetailMap().values());
            if(!CollectionUtils.isEmpty(alertDetails)){
                alertDetails.forEach(item->{
                    if(!CollectionUtils.isEmpty(item.getAlertItemMap().values())){
                        alertItems.addAll(item.getAlertItemMap().values());
                    }
                });
            }
        }
        if(!CollectionUtils.isEmpty(alertItems)){
            for (AlertItem item : alertItems) {
                if(pushTime == null){
                    item.setIsPush(true);
                    needPush = true;
                }else if(item.getCreateTime().isAfter(pushTime)){
                    item.setIsPush(true);
                    needPush = true;//只要有一个需要推送就推送
                }else {
                    item.setIsPush(false);
                }
            }
        }
        return needPush;
    }

    /**
     * 格式化 推送alertItem 设置每个item是否需要push
     * @param alertCenterList
     * @param flag
     * @param broadCastChannel
     * @return
     */
    public List<AlertCenter> formatItems(List<AlertCenter> alertCenterList,boolean flag,BroadCastChannel broadCastChannel){
        if(CollectionUtils.isEmpty(alertCenterList)) return null;
        alertCenterList.forEach(alertCenter->{
            List<AlertItem> alertItems = new ArrayList<>();
            if(!CollectionUtils.isEmpty(alertCenter.getAlertDetailMap())){
                List<AlertDetail> alertDetails = new ArrayList<>(alertCenter.getAlertDetailMap().values());
                if(!CollectionUtils.isEmpty(alertDetails)){
                    alertDetails.forEach(item->{
                        if(!CollectionUtils.isEmpty(item.getAlertItemMap().values())){
                            alertItems.addAll(item.getAlertItemMap().values());
                        }
                    });
                }
            }
            long timeOut = broadCastChannel.getTimeOut() * 1000;
            long nowTime = System.currentTimeMillis();
            if(!CollectionUtils.isEmpty(alertItems)){
                for (AlertItem item : alertItems) {
                    long createTime = item.getCreateTime().atZone(ZoneId.systemDefault()).toInstant().toEpochMilli();
                    //如果是延时 item过了延时时间则推送
                    if(flag){
                        if(nowTime - createTime >=timeOut){
                            item.setIsPush(true);
                        }else {
                            item.setIsPush(false);
                        }
                    }else{
                        item.setIsPush(true);
                    }
                }
            }
        });
        return alertCenterList;
    }

    /**
     * 保存 广播订阅 对应的用户信息
     * @param broadCastSubscriptionDTO
     */
    public void saveChannelSubscription(BroadCastSubscriptionDTO broadCastSubscriptionDTO){
        if(null == broadCastSubscriptionDTO || CollectionUtils.isEmpty(broadCastSubscriptionDTO.getChannelIds())) return ;
        List<BroadCastSubscription> broadCastSubscriptionList = new ArrayList<>();
        broadCastSubscriptionDTO.getChannelIds().forEach(item->{
            BroadCastSubscription broadCastSubscription = new BroadCastSubscription();
            broadCastSubscription.setBroadCastId(item);
            broadCastSubscription.setUserId(broadCastSubscriptionDTO.getUserId());
            broadCastSubscription.setUserName(broadCastSubscriptionDTO.getUserName());
            broadCastSubscription.setUserMail(broadCastSubscriptionDTO.getUserMail());
            broadCastSubscriptionList.add(broadCastSubscription);
        });
        broadCastSubscriptionRepository.saveAll(broadCastSubscriptionList);
    }

    /**
     * 根据用户id 获取关联的信息
     * @param userId
     * @return
     */
    public List<BroadCastSubscription> getChannelSubscriptionBYUserId(String userId){
        return broadCastSubscriptionRepository.findAllByUserId(userId);
    }

    /**
     * 根据频道ID 获取关联的邮箱列表
     * @param channelId
     * @return
     */
    public List<String> getChannelSubscriptionByChannelId(String channelId){
        List<BroadCastSubscription> list = broadCastSubscriptionRepository.findAllByBroadCastId(channelId);
        List<String> result = new ArrayList<>();
        list.forEach(item->{
            result.add(item.getUserMail());
        });
        return result;
    }

    /**
     * 删除频道关联信息
     * @param ids
     */
    public void deleteChannelSubscription(List<String> ids){
        broadCastSubscriptionRepository.deleteByIdIn(ids);
    }

    public PageResponseData<AlertCenter> getDBAlertCenters(AlertCenterSearchParam param) throws Exception {
        Query query = param.buildQuery();
        SpringDataPageable pageable = new SpringDataPageable();
        //开始页
        pageable.setPageNumber(param.getCurrent());
        if (!param.pageSizeCheck()){
            throw new Exception("页面参数异常，请调整每页显示记录条数");
        }
        //每页条数
        pageable.setPageSize(param.getSize());
        //查询出一共的条数
        Long total =  mongoTemplate.count(query, AlertCenter.class);
        Integer totalPage;
        if (total % param.getSize() == 0) {
            totalPage  = total.intValue() / param.getSize();
        } else {
            totalPage = total.intValue() / param.getSize() + 1;
        }
        //查询
        List<AlertCenter> list = mongoTemplate.find(query.with(pageable), AlertCenter.class);
        String languageTypes = UserThreadLocalManager.getUserLanguage();
        this.processAlertCenter(list,"All",languageTypes);
        PageResponseData<AlertCenter> pageResponseData = new PageResponseData<>();
        pageResponseData.setContent(list,param.getCurrent(),param.getSize(),total.intValue(),totalPage);
        return pageResponseData;
    }

    /**
     * 获取内存中小车类型的告警不分页
     * @param alertType
     * @param siteId
     * @return
     * @throws Exception
     */
    public List<AlertCenter> getAlertCentersByType(AlertType alertType,Integer siteId) throws Exception {
        String languageTypes = UserThreadLocalManager.getUserLanguage();
        CommonSiteMemory commonSiteMemory=commonSiteMemoryManager.getSiteMemory(siteId);
        Map<String, AlertCenter> alertCenterMap = commonSiteMemory.getAlertCenterMap();
        List<AlertCenter> result = new ArrayList<>();
        if(!CollectionUtils.isEmpty(alertCenterMap)){
            result = alertCenterMap.values().stream().filter(alertCenter -> alertType.equals(alertCenter.getAlertType()) && !alertCenter.getIsDismissed()).collect(Collectors.toList());
        }
        return this.processAlertCenter(result,"All",languageTypes);
    }


    /**
     * 批量完成处理，并记录处理人，处理时间
     */
    public void batchUpdateAlertCenter(List<String> ids,Integer siteId) {
        //判断ids集合是否为空，不为空批量更新
        if (!CollectionUtils.isEmpty(ids)){
            List<AlertCenter> updateList = alertCenterRepository.findAllByIdIn(ids);
            List<AlertCenter> saveList = new ArrayList<>();
            CommonSiteMemory commonSiteMemory=commonSiteMemoryManager.getSiteMemory(siteId);
            Map<String, AlertCenter> alertCenterMap=commonSiteMemory.getAlertCenterMap();
            if(!CollectionUtils.isEmpty(updateList)){
                updateList.forEach(item->{
                    //查找 系统内存中关联数据
                    List<AlertCenter> mAlertCenterList = alertCenterMap.values().stream().filter(x->item.getId().equals(x.getId())).collect(Collectors.toList());
                    if(!CollectionUtils.isEmpty(mAlertCenterList)){
                        AlertCenter mAlertCenter = mAlertCenterList.get(0);
                        if(mAlertCenter != null){
                            mAlertCenter.setIsDismissed(true);
                            mAlertCenter.setUpdateTime(LocalDateTime.now());
                            mAlertCenter.setDismissedTime(LocalDateTime.now());
                            mAlertCenter.setDismissedUserName(UserThreadLocalManager.getUserName());
                            mAlertCenter.setUpdatedByUser(UserThreadLocalManager.getUserName());
                            deleteAlertCenter(mAlertCenter.getAlertType(),mAlertCenter.getChargerId(),mAlertCenter.getVehicleCode(),mAlertCenter.getTaskId(),mAlertCenter.getVehicleType(),commonSiteMemory);
                            //如果解除小车 类型的错误 重置状态 用于前端显示 小车感叹号图标状态
                            if(!StringUtils.isEmpty(mAlertCenter.getVehicleCode())){
                                String vehicleCode = mAlertCenter.getVehicleCode();
                                VehicleWorkStatusDTO vehicleWorkStatusDTO = commonSiteMemory.getVehicleWorkStatus(vehicleCode,mAlertCenter.getVehicleModel());
                                if(vehicleWorkStatusDTO!=null){
                                    vehicleWorkStatusDTO.setAlertItemLevel(null);
                                }
                            }
                        }
                        saveList.add(mAlertCenter);
                    }else{
                        item.setIsDismissed(true);
                        item.setUpdateTime(LocalDateTime.now());
                        item.setDismissedTime(LocalDateTime.now());
                        item.setDismissedUserName(UserThreadLocalManager.getUserName());
                        item.setUpdatedByUser(UserThreadLocalManager.getUserName());
                    }
                });
//                alertCenterRepository.saveAll(saveList);
                alertCenterRepository.deleteAll(updateList);
            }
            this.pushAlertToMonitor(siteId, false, null);
        }

    }


    /**
     * 批量处理小车的告警信息并 处理一下看是否可以退出错误状态
     */
    public void batchHandleVehicleAlertCenter(List<VehicleInfoDTO> vehicleInfoDTOS,Integer siteId) {
        if(!CollectionUtils.isEmpty(vehicleInfoDTOS)){
            List<AlertCenter> saveList = new ArrayList<>();
            vehicleInfoDTOS.forEach(vehicleInfo->{
                String vehicleCode = vehicleInfo.getVehicleCode();
                String vehicleType = vehicleInfo.getVehicleType();
                if(!StringUtils.isEmpty(vehicleCode) && !StringUtils.isEmpty(vehicleType)){
                    CommonSiteMemory commonSiteMemory=commonSiteMemoryManager.getSiteMemory(siteId);
                    Map<String, AlertCenter> alertCenterMap=commonSiteMemory.getAlertCenterMap();
                    if(!CollectionUtils.isEmpty(alertCenterMap)){
                        List<AlertCenter> updateList = alertCenterMap.values().stream().filter(item->!item.getIsDismissed() &&
                                item.getVehicleCode().equals(vehicleCode) &&
                                item.getVehicleType().equals(vehicleType)).collect(Collectors.toList());
                        updateList.forEach(item->{
                            //查找 系统内存中关联数据
                            List<AlertCenter> mAlertCenterList = alertCenterMap.values().stream().filter(x->item.getId().equals(x.getId())).collect(Collectors.toList());
                            if(!CollectionUtils.isEmpty(mAlertCenterList)){
                                AlertCenter mAlertCenter = mAlertCenterList.get(0);
                                if(mAlertCenter != null){
                                    mAlertCenter.setIsDismissed(true);
                                    mAlertCenter.setUpdateTime(LocalDateTime.now());
                                    mAlertCenter.setDismissedTime(LocalDateTime.now());
                                    mAlertCenter.setDismissedUserName(UserThreadLocalManager.getUserName());
                                    mAlertCenter.setUpdatedByUser(UserThreadLocalManager.getUserName());
                                    deleteAlertCenter(mAlertCenter.getAlertType(),mAlertCenter.getChargerId(),mAlertCenter.getVehicleCode(),mAlertCenter.getTaskId(),mAlertCenter.getVehicleType(),commonSiteMemory);
                                    //如果解除小车 类型的错误 重置状态 用于前端显示 小车感叹号图标状态
                                    if(!StringUtils.isEmpty(mAlertCenter.getVehicleCode())){
                                        VehicleWorkStatusDTO vehicleWorkStatusDTO = commonSiteMemory.getVehicleWorkStatus(vehicleCode,mAlertCenter.getVehicleModel());
                                        if(vehicleWorkStatusDTO!=null){
                                            vehicleWorkStatusDTO.setAlertItemLevel(null);
                                        }
                                    }
                                }
                                saveList.add(mAlertCenter);
                            }else{
                                item.setIsDismissed(true);
                                item.setUpdateTime(LocalDateTime.now());
                                item.setDismissedTime(LocalDateTime.now());
                                item.setDismissedUserName(UserThreadLocalManager.getUserName());
                                item.setUpdatedByUser(UserThreadLocalManager.getUserName());
                                saveList.add(item);
                            }
                        });
                    }
                    this.pushAlertToMonitor(siteId, false, null);
                }
            });
            if(!CollectionUtils.isEmpty(saveList)){
                alertCenterRepository.deleteAll(saveList);
            }
//            alertCenterRepository.saveAll(saveList);
        }
    }

    /**
     * 全部解除告警中心记录
     */
    public void updateAllAlertCenter(Integer siteId) {
        List<AlertCenter> unDismissedList = alertCenterRepository.getAllByIsDismissedAndSiteId(false,siteId);
        if (!CollectionUtils.isEmpty(unDismissedList)){
            List<AlertCenter> saveList = new ArrayList<>();
            CommonSiteMemory commonSiteMemory=commonSiteMemoryManager.getSiteMemory(siteId);
            Map<String, AlertCenter> alertCenterMap=commonSiteMemory.getAlertCenterMap();
            unDismissedList.forEach(item->{
                List<AlertCenter> mAlertCenterList = alertCenterMap.values().stream().filter(x->item.getId().equals(x.getId())).collect(Collectors.toList());
                if(!CollectionUtils.isEmpty(mAlertCenterList)){
                    AlertCenter mAlertCenter = mAlertCenterList.get(0);
                    if(mAlertCenter != null){
                        mAlertCenter.setIsDismissed(true);
                        mAlertCenter.setUpdateTime(LocalDateTime.now());
                        mAlertCenter.setDismissedTime(LocalDateTime.now());
                        mAlertCenter.setDismissedUserName(UserThreadLocalManager.getUserName());
                        mAlertCenter.setUpdatedByUser(UserThreadLocalManager.getUserName());
                        deleteAlertCenter(mAlertCenter.getAlertType(),mAlertCenter.getChargerId(),mAlertCenter.getVehicleCode(),mAlertCenter.getTaskId(),mAlertCenter.getVehicleType(),commonSiteMemory);
                        //如果解除小车 类型的错误 重置状态 用于前端显示 小车感叹号图标状态
                        if(!StringUtils.isEmpty(mAlertCenter.getVehicleCode())){
                            String vehicleCode = mAlertCenter.getVehicleCode();
                            VehicleWorkStatusDTO vehicleWorkStatusDTO = commonSiteMemory.getVehicleWorkStatus(vehicleCode,mAlertCenter.getVehicleModel());
                            if(vehicleWorkStatusDTO!=null){
                                vehicleWorkStatusDTO.setAlertItemLevel(null);
                            }
                        }
                    }
                    saveList.add(mAlertCenter);
                }else{
                    item.setIsDismissed(true);
                    item.setUpdateTime(LocalDateTime.now());
                    item.setDismissedTime(LocalDateTime.now());
                    item.setDismissedUserName(UserThreadLocalManager.getUserName());
                    item.setUpdatedByUser(UserThreadLocalManager.getUserName());
                    saveList.add(item);
                }
            });
//            alertCenterRepository.saveAll(saveList);
            if(!CollectionUtils.isEmpty(unDismissedList)){
                alertCenterRepository.deleteAll(unDismissedList);
            }
            this.pushAlertToMonitor(siteId, false, null);
        }

    }

    /**
     * 推送新增告警信息至页面
     */
    public void pushAlertToMonitor(Integer siteId, boolean hasNewError, AlertCenter alertCenter) {
        Integer countNumber = this.getAlertCenterCount(siteId);
        AlertCenterChangeHtmlDTO alertCenterChangeHtmlDTO = new AlertCenterChangeHtmlDTO(countNumber, hasNewError, alertCenter);
        String vehicleCode = "";
        String alertType = "";
        String taskId = "";
        if (alertCenter != null) {
            vehicleCode = alertCenter.getVehicleCode();
            String vehicleUniqueId = Util.createId(siteId, alertCenter.getVehicleModel(), vehicleCode);
            CommonSiteMemory siteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
            List<ResourceGroup> resourceGroupByMember = siteMemory.getResourceGroupByMember(Arrays.asList(vehicleUniqueId));
            if (!CollectionUtils.isEmpty(resourceGroupByMember)){
                List<String> groupNames = resourceGroupByMember.stream().map(ResourceGroup::getGroupName).collect(Collectors.toList());
                alertCenter.setVehicleGroup(groupNames);
            }
            String languageTypes = UserThreadLocalManager.getUserLanguage();
            alertCenter = this.processAlertCenter(Arrays.asList(alertCenter), "All", languageTypes).get(0);
            this.processAlertCenterTime(alertCenter);
            alertCenterChangeHtmlDTO.setAlertCenter(alertCenter);
            alertType = alertCenter.getAlertType().toString();
            taskId = alertCenter.getTaskId();
        }
//        String message = Util.DATE_GSON.toJson(alertCenterChangeHtmlDTO);

        rmsLogService.info(siteId, "发送了一条告警至页面，告警小车[{}],告警类型[{}],任务id[{}]",vehicleCode,alertType,taskId);
        messagePub.sendString(Util.GSON.toJson(alertCenterChangeHtmlDTO), DaoPubMonitorTopic.MONITOR_ALERT_CENTER + Util.getMonitorPrefix(siteId));
    }

    /**
     * 将告警中心根据I18N格式化
     *
     * @return
     */
    private List<AlertCenter> processAlertCenter(List<AlertCenter> alertCenterList, String vehicleType, String languageType) {
        if (CollectionUtils.isEmpty(alertCenterList)) {
            return new ArrayList<>(1);
        }
        for (AlertCenter alertCenter : alertCenterList) {
            List<String> keys = new ArrayList<>();
            if(!CollectionUtils.isEmpty(alertCenter.getAlertDetailMap())){
                List<AlertItem> alertItems = new ArrayList<>();
                //转换前端显示用结构
                alertCenter.getAlertDetailMap().values().forEach(item->{
                    if(!CollectionUtils.isEmpty(item.getAlertItemMap())){
                        item.getAlertItemMap().values().forEach(x->{
                            AlertItem alertItem = new AlertItem();
                            keys.add(x.getAlertNameI18NKey());
                            keys.add(x.getAlertContentI18NKey());
                            keys.add(x.getAlertAdviceI18NKey());
                            Map<String, String> valueMap = i18nService.batchGetValueFromI18N(keys, languageType);
                            if(!CollectionUtils.isEmpty(valueMap)){
                                alertItem.setAlertNameI18NKey(valueMap.get(x.getAlertNameI18NKey()));
                                alertItem.setAlertAdviceI18NKey(valueMap.get(x.getAlertAdviceI18NKey()));
//                                alertItem.setAlertContentI18NKey(valueMap.get(x.getAlertContentI18NKey()));
                                String detailValue = valueMap.get(x.getAlertContentI18NKey());
                                if (!StringUtils.isEmpty(detailValue)) {
                                    FormattingTuple ft = MessageFormatter.arrayFormat(detailValue, x.getArguments());
                                    alertItem.setAlertContentI18NKey(ft.getMessage());
                                }else{
                                    alertItem.setAlertContentI18NKey(x.getAlertContentI18NKey());
                                }
                            }
                            alertItem.setAlertItemType(x.getAlertItemType());
                            alertItem.setAlertItemLevel(x.getAlertItemLevel());
                            alertItem.setAlertCount(x.getAlertCount());
                            alertItem.setAlertCode(x.getAlertCode());
                            alertItem.setCellId(x.getCellId());
                            alertItem.setLocationId(x.getLocationId());
                            alertItem.setCreateTime(x.getCreateTime());
                            alertItem.setUpdateTime(x.getUpdateTime());
                            alertItem.setArguments(x.getArguments());
                            alertItems.add(alertItem);
                        });
                    }
                });
                alertCenter.setAlertItemList(alertItems);
            }
            if(!StringUtils.isEmpty(alertCenter.getVehicleCode())){
                String vehicleCode = alertCenter.getVehicleCode();
                Integer siteId = alertCenter.getSiteId();
                CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
                VehicleInfo vehicleInfo = commonSiteMemory.getVehicleInfoByVehicleCode(vehicleCode,alertCenter.getVehicleModel());
                if(null!=vehicleInfo){
                    //接口跳转小车信息用
                    alertCenter.setVehicleType(vehicleInfo.getVehicleType());
                    alertCenter.setVehicleModel(vehicleInfo.getVehicleModel());
                }
            }
            if (alertCenter.getVehicleType() != null){
                String translate = vehicleService.getVehicleTypeTranslate(alertCenter.getSiteId(), alertCenter.getVehicleType());
                alertCenter.setVehicleTypeName(translate);
            }
        }
        return alertCenterList;
    }

    /**
     * 转换问题处理的时间格式
     */
    private void processAlertCenterTime(AlertCenter alertCenter) {
        String timeZoneId = formTemplateService.getParamValue(alertCenter.getSiteId(), "All", TemplateConstant.CLIENT_TIMEZONE_ID, "");
        alertCenter.setDismissedTime(DateUtil.getLocalDateTimeByTineZone(alertCenter.getDismissedTime(), timeZoneId));
        alertCenter.setCreateTime(DateUtil.getLocalDateTimeByTineZone(alertCenter.getCreateTime(), timeZoneId));
        alertCenter.setUpdateTime(DateUtil.getLocalDateTimeByTineZone(alertCenter.getUpdateTime(), timeZoneId));
    }


    /**
     * 获取区域下问题总数
     *
     * @param siteId
     * @return
     */
    public Integer getAlertCenterCount(Integer siteId) {
        CommonSiteMemory  commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        Map<String, AlertCenter> alertCenterMap = commonSiteMemory.getAlertCenterMap();
        int count;
        if(CollectionUtils.isEmpty(alertCenterMap)){
            count = 0;
        }else{
            count= (int) alertCenterMap.values().stream().filter(item->!item.getIsDismissed()).count();
        }
        return count;
    }

    /**
     * 获取区域下error问题总数
     *
     * @param siteId
     * @return
     */
    public Integer getErrorAlertCenterCount(Integer siteId) {
        CommonSiteMemory  commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        int count = 0;
        Map<String, VehicleWorkStatusDTO> vehicleWorkStatusMap = commonSiteMemory.getVehicleWorkStatusMap();
        if(!CollectionUtils.isEmpty(vehicleWorkStatusMap)){
            count = (int) vehicleWorkStatusMap.values().stream().filter(item->item.getAlertItemLevel()!=null && AlertItemLevel.ERROR.equals(item.getAlertItemLevel())).count();
        }
        return count;
    }

    /**
     *根据参数类型获取告警中心关联数据
     * @param siteId
     * @return
     */
    public List<AlertCenter> getAlertCentersBYTaskIdOrVehicleCode(Integer siteId,String taskId,String vehicleCode,String vehicleModel) {
        CommonSiteMemory  commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        Map<String, AlertCenter> alertCenterMap = commonSiteMemory.getAlertCenterMap();
        if(CollectionUtils.isEmpty(alertCenterMap)) return null;
        alertCenterMap.values().forEach(item->{
            VehicleInfo vehicleInfo = commonSiteMemory.getVehicleInfoByVehicleCode(item.getVehicleCode(),item.getVehicleModel());
            if(vehicleInfo!=null){
                item.setVehicleType(vehicleInfo.getVehicleType());
                item.setVehicleModel(vehicleInfo.getVehicleModel());
            }
        });
        List<AlertCenter> alertCenterList;
        if(!StringUtils.isEmpty(taskId)){
            if(!StringUtils.isEmpty(vehicleCode)){
                alertCenterList=alertCenterMap.values().stream().filter(item->taskId.equals(item.getTaskId()) && vehicleCode.equals(item.getVehicleCode()) && vehicleModel.equals(item.getVehicleModel())).collect(Collectors.toList());
            }else{
                alertCenterList=alertCenterMap.values().stream().filter(item->taskId.equals(item.getTaskId())).collect(Collectors.toList());
            }
        }else{
            if(!StringUtils.isEmpty(vehicleCode)){
                alertCenterList=alertCenterMap.values().stream().filter(item->vehicleCode.equals(item.getVehicleCode()) && vehicleModel.equals(item.getVehicleModel())).collect(Collectors.toList());
            }else{
                alertCenterList = new ArrayList<>();
            }
        }
        if(!CollectionUtils.isEmpty(alertCenterList)){
            String languageTypes = UserThreadLocalManager.getUserLanguage();
            this.processAlertCenter(alertCenterList,"All",languageTypes);
        }
        return alertCenterList;
    }

    /**
     * 根据id获取告警中心信息
     * @param id
     */
    public AlertCenter getAlertCenterById(String id) {
        String languageType = UserThreadLocalManager.getUserLanguage();
        AlertCenter alertCenter = alertCenterRepository.getById(id);
        if(alertCenter == null) return null;
        List<AlertCenter> alertCenters = Arrays.asList(alertCenter);
        alertCenters = this.processAlertCenter(alertCenters, alertCenter.getVehicleType(), languageType);
        return alertCenters.get(0);
    }

    /**
     * 根据vehicleCode处理全部的vehicle的异常
     *
     * @param siteId
     * @param vehicleCode
     */
    public void handAlertCenterByVehicleCode(Integer siteId, String vehicleCode) {
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        Map<String, AlertCenter> alertCenterMap = commonSiteMemory.getAlertCenterMap();
        if(StringUtils.isEmpty(vehicleCode)) return;
        if(CollectionUtils.isEmpty(alertCenterMap.values())) return;
        List<String> ids = alertCenterMap.values().stream().filter(item->vehicleCode.equals(item.getVehicleCode())).map(AlertCenter::getId).collect(Collectors.toList());
        if(CollectionUtils.isEmpty(ids)) return;
        //批量更新任务状态
        this.batchUpdateAlertCenter(ids,siteId);
    }

    //广播频道 告警信息推送
    public void broadCastWarningInfo(Integer siteId) {
        if (commonSiteMemoryManager.isSystemLock()) {
            try {
                //匹配 广播频道告警消息推送
                List<BroadCastChannel> broadCastChannelList = broadCastChannelRepository.findAllBySiteId(siteId);
                List<BroadCastChannel> channelList = broadCastChannelList.stream().filter(BroadCastChannel::getIsOpen).collect(Collectors.toList());
                CommonSiteMemory commonSiteMemory =commonSiteMemoryManager.getSiteMemory(siteId);
                if(!CollectionUtils.isEmpty(channelList)){
                    channelList.forEach(item->{
                        List<AlertCenter> pushList = getBoardCastAlertCenterList(siteId,item);
                        //todo 频道设置如果没有信息是否推送
                        if(CollectionUtils.isEmpty(pushList) && !item.getPushWithoutAlert()) return;
                        String address= mainAppService.findWebAddress();
                        Long pushTime = item.getTriggerTime();
                        Long nowTime = System.currentTimeMillis();
                        //如果是第一次推送 或者 到达推送周期则推送 延时推送cycle 是0
                        if(item.getCycle() * 1000 <= nowTime-pushTime){
                            //todo ContentType 非异常报警

                            //如果广播是订阅类型的
                            if(null!=item.getIsSubscribe() && item.getIsSubscribe()){
                                List<String> userEmails = getChannelSubscriptionByChannelId(item.getId());
                                String language = item.getLanguageType();
                                switch (item.getBroadCastPattern()){
                                    //待添加其他类型
                                    case Email :
                                        alertCenterEmailService.sendAlertCenterEmail(siteId,userEmails,pushList,language);
                                        break;
                                }
                            }else{
                                switch (item.getBroadCastPattern()){
                                    //待添加其他类型
                                    case DingTalk:
                                        doSendDingTaskMsg(item,pushList,address);
                                        break;
                                }
                            }
                            item.setTriggerTime(nowTime);
                            //增量推送更新人员记录推送时间
                            if(BroadCastType.Increment.equals(item.getBroadCastType())){
                                if(!CollectionUtils.isEmpty(pushList)){
                                    pushList.forEach(x->{
                                        Map<String,Long> timeMap;
                                        if(CollectionUtils.isEmpty(x.getPushTimeMap())){
                                            timeMap= new HashMap<>();
                                        }else{
                                            timeMap = x.getPushTimeMap();
                                        }
                                        timeMap.put(item.getId(),System.currentTimeMillis());
                                        x.setPushTimeMap(timeMap);
                                    });
                                    alertCenterRepository.saveAll(pushList);
                                }
                            }
                        }
                    });
                    broadCastChannelRepository.saveAll(channelList);
                }
                Map<String, AlertCenter> alertCenterMap=commonSiteMemory.getAlertCenterMap();
                //清掉过期 warning 信息
                Iterator<AlertCenter> iterator = alertCenterMap.values().iterator();
                while(iterator.hasNext()){
                    AlertCenter alertCenter = iterator.next();
                    long nowTime = System.currentTimeMillis();
                    long existTime = alertCenter.getExistTime();
                    long createTime =alertCenter.getCreateTime().atZone(ZoneId.systemDefault()).toInstant().toEpochMilli();
                    if(existTime == 0 || existTime == -1) continue;
                    if(nowTime - createTime >existTime){
                        iterator.remove();
                    }
                }
            } catch (Exception e) {
                rmsLogService.error(siteId, "broadCastWarningInfo线程异常[{}]!", Util.getExceptionInfo(e));

            }
        }
    }

    /**
     * 记录 路径执行超时 告警
     * @param vehicleInfo
     * @param siteId
     */
    public void recordPathActionTimeOutAlert(VehicleInfo vehicleInfo,Integer siteId){
        if(vehicleInfo == null) return;
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        PathActionTask pathActionTask = null;
        if (null != commonSiteMemory && vehicleInfo.getId() != null) {
            Map<String, PathActionTask> pathActionTaskMap = commonSiteMemory.getPathActionTaskMap();
            if (null != pathActionTaskMap && pathActionTaskMap.containsKey(vehicleInfo.getId())) {
                pathActionTask = pathActionTaskMap.get(vehicleInfo.getId());
            }
        }
        if(pathActionTask == null) return;
        long arriveTime = vehicleInfo.getArriveTime();
        Integer vehicleNochangeLockTimeout = formTemplateService.getParamValue(siteId, "All", "vehicleNochangeLockTimeout", 120000);
        long nowTime = System.currentTimeMillis();
        ZoneId zoneId = ZoneId.systemDefault();
        LocalDateTime taskCreateTime = pathActionTask.getCreateTime();
        long taskCreateTimeMilli = taskCreateTime.atZone(zoneId).toInstant().toEpochMilli();
        //如果 小车到达时间在任务创建之前则用任务创建时间判断
        if(taskCreateTimeMilli > arriveTime){
            arriveTime = taskCreateTimeMilli;
        }
        long outTime = nowTime - arriveTime;
        //判断小车在点位上停留时间 超过配置的超时时间
        if(outTime > vehicleNochangeLockTimeout){
            String locationId = vehicleInfo.getCurrentLocationId();
            List<OrderNode>  orderNodes = pathActionTask.getOrderNodes();
            List<OrderEdge>  orderEdges = pathActionTask.getOrderEdges();
            if(locationId!=null){
                if(!CollectionUtils.isEmpty(orderNodes) && !CollectionUtils.isEmpty(orderEdges)){
                    for (OrderNode orderNode : orderNodes) {
                        if(orderNode.getNodePosition().getLocationId()!=null && orderNode.getNodePosition().getLocationId().equals(locationId) && orderNode.isReleased()){

                            boolean sendAlert = true;
                            if (orderNode.getSequenceId().intValue() == (orderNodes.size() - 1)) {
                                sendAlert = false;
                            }
                            if (null != orderNode.getCellEventAction() && orderNode.getCellEventAction().containsKey(ActionType.Pause.toString())) {
                                sendAlert = false;
                            }
                            if(ActionState.FINISHED.equals(orderNode.getActionState())){
                                int index = orderNode.getSequenceId();
                                OrderEdge orderEdge = null;
                                if(index < orderEdges.size()){
                                    orderEdge = orderEdges.get(index);
                                }
                                if(orderEdge == null || orderEdge.getReleased() == null || !orderEdge.getReleased()){
                                    sendAlert = false;
                                }
                            }
//                            if(orderEdge!= null && orderEdge.getReleased() !=null && orderEdge.getReleased()){
                            if(sendAlert){
                                boolean isExist = commonSiteMemory.checkAlert(AlertType.TASK_ALERT,vehicleInfo.getVehicleCode(),pathActionTask.getTaskId(),vehicleInfo.getVehicleType(),AlertErrorCode.TASK_PATH_ACTION_EXECUTING_OVERTIME);
                                if(!isExist){
                                    recordAlertCenter(false,AlertType.TASK_ALERT,ErrorLevel.WARN,null,pathActionTask.getTaskId(),vehicleInfo.getVehicleCode(),vehicleInfo.getVehicleCode(),vehicleInfo.getVehicleModel(),siteId,
                                            AlertErrorCode.TASK_PATH_ACTION_EXECUTING_OVERTIME, MessageConstant.TASK_PATH_ACTION_EXECUTING_OVERTIME_NAME,MessageConstant.TASK_PATH_ACTION_EXECUTING_OVERTIME_CONTENT,AlertItemType.SYSTEM,locationId,outTime/1000);
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    public void removeLocationAlert(VehicleInfo vehicleInfo,Integer siteId){
        try {
            if(vehicleInfo == null) return;
            String vehicleCode = vehicleInfo.getVehicleCode();
            String vehicleType = vehicleInfo.getVehicleType();
            String locationId = vehicleInfo.getCurrentLocationId();
            if(StringUtils.isEmpty(locationId) || StringUtils.isEmpty(vehicleCode) || StringUtils.isEmpty(vehicleType)) return;
            CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
            Map<String, AlertCenter> alertCenterMap = commonSiteMemory.getAlertCenterMap();
            if (StringUtils.isEmpty(vehicleCode)|| StringUtils.isEmpty(vehicleType)) return;
            if(CollectionUtils.isEmpty(alertCenterMap)) return;
            AlertCenter alert = null;
            for (String key : alertCenterMap.keySet()) {
                AlertCenter alertCenter = alertCenterMap.get(key);
                if (alertCenter != null && vehicleCode.equals(alertCenter.getVehicleCode())
                        && vehicleType.equals(alertCenter.getVehicleType()) && AlertType.VEHICLE_ALERT.equals(alertCenter.getAlertType())) {
                    alert = alertCenter;
                    break;
                }
            }
            if(alert == null) return;
            if(!CollectionUtils.isEmpty(alert.getAlertDetailMap())){
                Collection<AlertDetail> details = alert.getAlertDetailMap().values();
                Iterator<AlertDetail> iterator = details.iterator();
                while (iterator.hasNext()){
                    AlertDetail alertDetail = iterator.next();
                    Map<String,AlertItem> alertItemMap = alertDetail.getAlertItemMap();
                    if(!CollectionUtils.isEmpty(alertItemMap)){
                        Iterator<String> iter = alertItemMap.keySet().iterator();
                        while (iter.hasNext()){
                            String key = iter.next();
                            AlertItem item = alertItemMap.get(key);
                            if(!locationId.equals(item.getLocationId()) && !"LOW_BATTERY".equals(item.getAlertCode())){
                                iter.remove();
                            }
                        }
                    }
                }
            }
        }catch (Exception e){
            rmsLogService.error(siteId,"检测小车[{}]告警状态出现错误[{}]", vehicleInfo.getVehicleCode(),Util.getExceptionInfo(e));
        }
    }

    public void saveAlertCenter(List<AlertCenter> alertCenters){
        alertCenterRepository.saveAll(alertCenters);
    }

    /**
     * 删除告警记录
     */

    public AlertCenter deleteAlertCenter(AlertType alertType, String chargerId, String vehicleCode, String taskId, String vehicleType, CommonSiteMemory commonSiteMemory) {
        if (alertType == null) return null;
        if (AlertType.TASK_ALERT.equals(alertType) && StringUtils.isEmpty(taskId)) return null;
        if (AlertType.CHARGER_ALERT.equals(alertType) && StringUtils.isEmpty(chargerId)) return null;
        if (AlertType.VEHICLE_ALERT.equals(alertType) && (StringUtils.isEmpty(vehicleCode) || StringUtils.isEmpty(vehicleType)))
            return null;
        String key = "";
        if (AlertType.TASK_ALERT.equals(alertType)) {
            key = taskId;
        }
        if (AlertType.CHARGER_ALERT.equals(alertType)) {
            key = chargerId;
        }
//        if (AlertType.VEHICLE_ALERT.equals(alertType)){key= vehicleCode;}
        if (AlertType.VEHICLE_ALERT.equals(alertType)) {
            key = vehicleType + "_" + vehicleCode;
        }
        AlertCenter alertCenter = commonSiteMemory.getAlertCenterMap().get(alertType + "_" + key);
        if (null != alertCenter) {
            //通过webHook推送信息给别人
            try {
                webHookPushService.pushAlertCenter(null, alertCenter);
            } catch (Exception exception) {
                rmsLogService.error(commonSiteMemory.getSiteId(), "获取webHook类异常[{}]", Util.getExceptionInfo(exception));
            }
        }
        commonSiteMemory.getAlertCenterMap().remove(alertType + "_" + key);
        return alertCenter;
    }

    /**
     * 删除告警记录中单条item
     */

    public AlertCenter deleteAlertCenterItem(AlertType alertType, String vehicleCode, String chargerId, String taskId, String vehicleType, String code, CommonSiteMemory commonSiteMemory) {
        if (alertType == null) return null;
        if (code == null) return null;
        if (AlertType.TASK_ALERT.equals(alertType) && StringUtils.isEmpty(taskId)) return null;
        if (AlertType.VEHICLE_ALERT.equals(alertType) && (StringUtils.isEmpty(vehicleCode) || StringUtils.isEmpty(vehicleType)))
            return null;
        if (AlertType.CHARGER_ALERT.equals(alertType) && StringUtils.isEmpty(chargerId)) return null;
        String key = "";
        if (AlertType.TASK_ALERT.equals(alertType)) {
            key = taskId;
        }
//        if (AlertType.VEHICLE_ALERT.equals(alertType)){key= vehicleCode;}
        if (AlertType.VEHICLE_ALERT.equals(alertType)) {
            key = vehicleType + "_" + vehicleCode;
        }
        if (AlertType.CHARGER_ALERT.equals(alertType)) {
            key = chargerId;
        }
        AlertCenter alertCenter = commonSiteMemory.getAlertCenterMap().get(alertType + "_" + key);
        if (alertCenter != null) {
            Map<String, AlertDetail> details = alertCenter.getAlertDetailMap();
            if (!CollectionUtils.isEmpty(details)) {
                for (String s : details.keySet()) {
                    AlertDetail alertDetail = details.get(s);
                    if (alertDetail != null && !CollectionUtils.isEmpty(alertDetail.getAlertItemMap())) {
//                        for (String s1 : alertDetail.getAlertItemMap().keySet()) {
//                            AlertItem alertItem = alertDetail.getAlertItemMap().get(s1);
//                            if(code.equals(alertItem.getAlertCode())){
//                                alertDetail.getAlertItemMap().remove(s1);
//                            }
//                        }
                        Iterator<String> iterator = alertDetail.getAlertItemMap().keySet().iterator();
                        while (iterator.hasNext()) {
                            String keySet = iterator.next();
                            AlertItem alertItem = alertDetail.getAlertItemMap().get(keySet);
                            if (code.equals(alertItem.getAlertCode())) {
                                iterator.remove();
                            }
                        }

                    }
                }
                //判断是否还存在告警没有则设置已处理
                boolean dismissFlag = true;
                for (String s : details.keySet()) {
                    AlertDetail alertDetail = details.get(s);
                    if (alertDetail != null && !CollectionUtils.isEmpty(alertDetail.getAlertItemMap())) {
                        dismissFlag = false;
                        break;
                    }
                }
                if (dismissFlag) {
                    VehicleWorkStatusDTO vehicleWorkStatusDTO = commonSiteMemory.getVehicleWorkStatus(vehicleCode, alertCenter.getVehicleModel());
                    if (vehicleWorkStatusDTO != null && vehicleWorkStatusDTO.getAlertItemLevel() != null) {
                        vehicleWorkStatusDTO.setAlertItemLevel(null);
                        alertCenter.setIsDismissed(true);
                        alertCenter.setDismissedTime(LocalDateTime.now());
                        alertCenter.setDismissedUserName(UserThreadLocalManager.getUserName());
                        alertCenter.setUpdatedByUser(UserThreadLocalManager.getUserName());
                        deleteAlertCenter(alertCenter.getAlertType(), alertCenter.getChargerId(), alertCenter.getVehicleCode(), alertCenter.getTaskId(), alertCenter.getVehicleType(), commonSiteMemory);
                    }
                }
            }
        }
        if (alertCenter != null && alertCenter.getId() == null) {
            alertCenter.setId(ObjectId.get().toString());
        }
        return alertCenter;
    }

}
