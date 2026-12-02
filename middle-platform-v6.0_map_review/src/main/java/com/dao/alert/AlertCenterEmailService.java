package com.dao.alert;

import com.dao.alert.entity.AlertCenter;
import com.dao.alert.entity.AlertDetail;
import com.dao.alert.entity.AlertItem;
import com.dao.common.log.RMSLogService;
import com.dao.memory.CommonSiteMemoryManager;
import com.dao.sso.entity.Site;
import com.dao.sso.service.MainAppService;
import com.dao.sso.service.SiteService;
import com.dao.template.entity.TemplateConstant;
import com.dao.template.service.FormTemplateService;
import com.dao.translate.I18nService;
import com.dao.vehicle.service.VehicleService;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.helpers.FormattingTuple;
import org.slf4j.helpers.MessageFormatter;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.DefaultResourceLoader;
import org.springframework.core.io.ResourceLoader;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.text.MessageFormat;
import java.util.*;

@Service
@Slf4j
public class AlertCenterEmailService {

    private RMSLogService rmsLogService;

    @Autowired
    private void inLogService(RMSLogService rmsLogService){
        rmsLogService.setLog(log);
        this.rmsLogService = rmsLogService;
    }

    @Autowired
    private FormTemplateService formTemplateService;

    @Autowired
    private I18nService i18nService;

    @Autowired
    private AlertCenterService alertCenterService;

    @Autowired
    private MainAppService mainAppService;

    @Autowired
    private SiteService siteService;

    @Autowired
    private CommonSiteMemoryManager commonSiteMemoryManager;

    @Autowired
    private VehicleService vehicleService;


    private static String siteKey = "wcs.problemRemindEmail.table.siteKey";
    private static String sendTime = "wcs.problemRemindEmail.table.sendTime";
    private static String problemErrorName = "wcs.problemRemindEmail.table.problemErrorName";
    private static String problemErrorDetail = "wcs.problemRemindEmail.table.problemErrorDetail";
    private static String errorNumber = "wcs.alertCenterEmail.table.errorNumber";
    private static String errorDetail = "wcs.alertCenterEmail.table.errorDetail";
    private static String alertType = "wcs.alertCenterEmail.table.alertType";
    private static String vehicleCode = "wcs.alertCenterEmail.table.vehicleCode";
    private static String vehicleType = "wcs.alertCenterEmail.table.vehicleType";
    private static String taskId = "wcs.alertCenterEmail.table.taskId";
    private static String alertCode = "wcs.alertCenterEmail.table.alertCode";
    private static String alertName = "wcs.alertCenterEmail.table.alertName";
    private static String alertCellId = "wcs.alertCenterEmail.table.alertCellId";

    private static List<String> EMAIL_I18N_KEY_LIST = new ArrayList<>(Arrays.asList(siteKey, sendTime, problemErrorName,
            problemErrorDetail,errorNumber,errorDetail,alertType,vehicleCode,taskId,vehicleType,alertCode,alertName,alertCellId));


    /**
     * 发送问题提醒邮件
     *
     * @param siteId
     */
    public void sendAlertCenterEmail(Integer siteId, List<String> receivers,List<AlertCenter> unHandleList,String language) {
//        if(CollectionUtils.isEmpty(unHandleList)) return;
        if (!CollectionUtils.isEmpty(receivers)){
            String webAddress= mainAppService.findWebAddress();
            String logoData= mainAppService.findLogo(webAddress);
            rmsLogService.info(siteId, "开始发送警告邮件");
            for (String receiver : receivers) {
                Site site = siteService.querySiteBySiteId(siteId);
                String siteName = "";
                if(site !=null){
                    siteName = site.getSiteName();
                }
                Date now = new Date();
                String title = this.getEmailTitle(siteId, siteName, language,now);
                String htmlContent = this.getHtmlContent(siteId, siteName , unHandleList,title, language,now);
                alertCenterService.sendAlertCenterEmail(siteId, title, htmlContent,receiver,logoData);
            }
        }

    }


    /**
     * 获取邮件的标题
     *
     * @param siteName
     * @return
     */
    private String getEmailTitle(Integer siteId, String siteName, String languageType,Date now) {
        String titleKey = "wcs.alertCenterEmail.title";
        String timeZoneId = formTemplateService.getParamValue(siteId,"All", TemplateConstant.CLIENT_TIMEZONE_ID, "");
//        String date = DateUtil.getZoneTime(new Date(), "MM-dd'T'HH:mm:sssZ", timeZoneId);
        String date = now.toLocaleString() + " UTC+"+ (0 - now.getTimezoneOffset() / 60);

        String title = i18nService.getValueFromI18nByLanguage(titleKey, languageType);
        if (!StringUtils.isEmpty(title)) {
            Object[] objects = new Object[2];
            objects[0] = siteName;
            objects[1] = date;
            FormattingTuple ft = MessageFormatter.arrayFormat(title, objects);
            title = ft.getMessage();
        }
        return title;
    }

    /**
     * 拼装邮件的HTML详情
     */
    private String getHtmlContent(Integer siteId, String siteName,  List<AlertCenter> unHandleList, String title, String languageType,Date now) {
        String buffer = this.getHtmlText();
        String tableText = this.getTableHtml(siteId, siteName, unHandleList, languageType,now);

        //填充html模板中的参数
        String htmlText = MessageFormat.format(buffer, title, tableText);
        //改变表格样式
        htmlText = htmlText.replaceAll("<h3>", "<h3 align=\"center\" style=\"margin: 20px 0px 0px 0px\">");
        htmlText = htmlText.replaceAll("<table>", "<table class=\"list\"  style=\"width: 100%;  font-size:12px; text-align:center; background-color: #eee\"  CELLSPACING=1>");
        htmlText = htmlText.replaceAll("<thead>", " <thead style=\"font-size:12px ;background: rgb(114, 181, 245); color: #fafafa;\">");
        htmlText = htmlText.replaceAll("<tbody>", "<tbody  style=\" background: #fafafa;\">");
        htmlText = htmlText.replaceAll("<td>", "<td style=\"padding:6px 10px; line-height: 150%;\">");
        return htmlText;
    }

    /**
     * 拼装HTML邮件中的表格部分
     *
     * @return
     */
    private String getTableHtml(Integer siteId, String siteName, List<AlertCenter> alertCenterList, String languageType,Date now) {

        Map<String, String> emailI18Values = i18nService.batchGetValueFromI18N(EMAIL_I18N_KEY_LIST, languageType);
        String timeZoneId = formTemplateService.getParamValue(siteId,"All", TemplateConstant.CLIENT_TIMEZONE_ID, "");
//        String date = DateUtil.getZoneTime(new Date(), "yyyy-MM-dd'T'HH:mm:sssZ", timeZoneId);
        String date = now.toLocaleString() + " UTC+"+ (0 - now.getTimezoneOffset() / 60);
        //生成总报告
        StringBuilder totalTable = new StringBuilder();
        totalTable.append("<table><tbody><tr><td class=\"title\">").append(emailI18Values.get(siteKey)).append("</td><td>").append(siteName).append("</td></tr>");
        totalTable.append("<tr><td class=\"title\">").append(emailI18Values.get(sendTime)).append("</td><td>").append(date).append("</td></tr>");


        //生成问题处理中心表
        StringBuilder alertCenterTable = new StringBuilder();
        if (!CollectionUtils.isEmpty(alertCenterList)) {
            int alertNum = 0;
            for (AlertCenter alertCenter : alertCenterList) {
                if(!CollectionUtils.isEmpty(alertCenter.getAlertDetailMap())){
                    for (AlertDetail alertDetail : alertCenter.getAlertDetailMap().values()) {
                        if(!CollectionUtils.isEmpty(alertDetail.getAlertItemMap())){
                            for (AlertItem value : alertDetail.getAlertItemMap().values()) {
                                if(value.getIsPush()){
                                    alertNum +=1;
                                }
                            }
                        }
                    }
                }
            }
            totalTable.append("<tr><td class=\"title\">").append(emailI18Values.get(errorNumber)).append("</td><td>").append(alertNum).append("</td></tr>");
            alertCenterTable.append("<h3>").append(emailI18Values.get(errorDetail)).append("</h3>");
            alertCenterTable.append("<table><thead><tr><td>").append(emailI18Values.get(alertType)).append("</td><td>")
                    .append(emailI18Values.get(vehicleCode)).append("</td><td>")
                    .append(emailI18Values.get(vehicleType)).append("</td><td>")
                    .append(emailI18Values.get(taskId)).append("</td><td>")
                    .append(emailI18Values.get(alertCode)).append("</td><td>")
                    .append(emailI18Values.get(alertName)).append("</td><td>")
                    .append(emailI18Values.get(alertCellId)).append("</td></tr></thead><tbody>");

            alertCenterList.forEach(alertCenter->{
                if (alertCenter.getVehicleType() != null){
                    String translate = vehicleService.getVehicleTypeTranslate(alertCenter.getSiteId(), alertCenter.getVehicleType(),languageType);
                    alertCenter.setVehicleTypeName(translate);
                }
            });

            for (AlertCenter alertCenter : alertCenterList) {
                if(CollectionUtils.isEmpty(alertCenter.getAlertDetailMap())) continue;
                List<AlertItem>  alertItems = new ArrayList<>();
                alertCenter.getAlertDetailMap().values().forEach(item->{
                    if(CollectionUtils.isEmpty(item.getAlertItemMap())) return;
                    alertItems.addAll(item.getAlertItemMap().values());
                });
                if(!CollectionUtils.isEmpty(alertItems)){
                    alertItems.forEach(item->{
                        if(item.getIsPush()){
                            alertCenterTable.append("<tr><td style=\"padding:6px 10px; line-height: 150%; width: 45px; \">").append(alertCenter.getAlertType())
                                    .append("</td><td style=\"padding:6px 10px; line-height: 150%; width: 50px ;\">").append(null==alertCenter.getVehicleCode()? "":alertCenter.getVehicleCode())
                                    .append("</td><td style=\"padding:6px 10px; line-height: 150%; width: 50px ;\">").append(null==alertCenter.getVehicleTypeName()? "":alertCenter.getVehicleTypeName())
                                    .append("</td><td style=\"padding:6px 10px; line-height: 150%; width: 50px ;\">").append(null==alertCenter.getTaskId()? "":alertCenter.getTaskId())
                                    .append("</td><td style=\"padding:6px 10px; line-height: 150%; width: 50px ;\">").append(null==item.getAlertCode()? "":item.getAlertCode())
                                    .append("</td><td style=\"padding:6px 10px; line-height: 150%; width: 50px ;\">").append(null==i18nService.getValueFromI18nByLanguage(item.getAlertNameI18NKey(),languageType)?"":i18nService.getValueFromI18nByLanguage(item.getAlertNameI18NKey(),languageType))
                                    .append("</td><td style=\"padding:6px 10px; line-height: 150%; width: 50px ;\">").append(null==item.getCellId()?"":item.getCellId()).append("</td></tr>");
//                                .append(AlertCenter.getLogId()).append("</td><td>").append(AlertCenter.getLocationId()).append("</td></tr>");
                        }
                    });
                }
            }
            alertCenterTable.append("</tbody></table>");
        } else {
            totalTable.append("<tr><td class=\"title\">").append(emailI18Values.get(errorNumber)).append("</td><td>0</td></tr>");
        }
        totalTable.append("</tbody></table>");

        return totalTable.toString() + alertCenterTable.toString();
    }

    /**
     * 获取HTML页面模板
     *
     * @return
     */
    private String getHtmlText() {
        //加载邮件html模板
        String fileName = "classpath:/problemRemindEmail.html";
        InputStream inputStream = null;
        BufferedReader fileReader = null;
        StringBuilder buffer = new StringBuilder();
        String line = "";
        try {
            ResourceLoader resourceLoader = new DefaultResourceLoader();
            inputStream = resourceLoader.getResource(fileName).getInputStream();
            fileReader = new BufferedReader(new InputStreamReader(inputStream));
            while ((line = fileReader.readLine()) != null) {
                buffer.append(line);
            }
        } catch (Exception e) {
            rmsLogService.apiError(null, e, "读取文件失败，fileName:{},errorMessage:[{}]", fileName, e.getMessage());
        } finally {
            try {
                assert inputStream != null;
                inputStream.close();
            } catch (IOException e) {
                e.printStackTrace();
                rmsLogService.error(null, "读取邮件模板后输入io流关闭出错");
            }
            try {
                assert fileReader != null;
                fileReader.close();
            } catch (IOException e) {
                e.printStackTrace();
                rmsLogService.error(null, "读取邮件模板后文件io流关闭出错");
            }
        }
        return buffer.toString();
    }

}
