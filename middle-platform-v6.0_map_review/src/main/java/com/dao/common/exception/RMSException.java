package com.dao.common.exception;


import com.dao.task.entity.VehicleTaskPrepare;
import com.dao.translate.I18nService;
import com.dao.util.SpringUtil;
import lombok.Data;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.helpers.FormattingTuple;
import org.slf4j.helpers.MessageFormatter;
import org.springframework.util.CollectionUtils;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

/**
 * wcs自定义异常类
 *
 * @author wangrifeng
 * @date 2019-02-26 15:21
 */
@Data
public class RMSException extends RuntimeException {

    /*I18nService i18nService = SpringUtil.getBean(I18nService.class);*/

    private String code;

    private String message;

    private String trackId;

    public RMSException() {
        super();
    }

    public RMSException(String code, String message, Object... arguments) {
        this.code = code;
        //message = i18nService.getValueFromI18n(message);
        I18nService i18nService = SpringUtil.getBean(I18nService.class);
        List<String> params = new ArrayList<>();
        if(i18nService != null){
            message = i18nService.getValueFromI18n(message);
            for (Object object : arguments){
                if (object.getClass().isArray()){
                    for (Object obj : (List<?>)object){
                        String valueFromI18n = i18nService.getValueFromI18n(obj.toString());
                        params.add(valueFromI18n);
                    }
                }
            }
        }
        if (StringUtils.isNotEmpty(message)) {
            FormattingTuple ft;
            if (CollectionUtils.isEmpty(params)){
                ft = MessageFormatter.arrayFormat(message, arguments);
            }else {
                ft = MessageFormatter.arrayFormat(message, params.toArray());
            }
            message = ft.getMessage();
        }
        this.message = message;
    }

    public RMSException(String code, VehicleTaskPrepare vehicleTaskPrepare) {
        this.code = code;
        //message = i18nService.getValueFromI18n(message);
        I18nService i18nService = SpringUtil.getBean(I18nService.class);
        if(i18nService  != null){
            message = i18nService.getValueFromI18n("platform.task.failed.canNotUseVehicle");
            FormattingTuple ft = MessageFormatter.arrayFormat(message, Arrays.asList(vehicleTaskPrepare.getVehicleUniqueId()).toArray());
            message = ft.getMessage();
        }
        for(Map.Entry<String,String> entry:vehicleTaskPrepare.getFailedReasonKeys().entrySet()){
            String key = entry.getKey();
            String value = entry.getValue();
            Map<String,List<String>> failedReason = vehicleTaskPrepare.getFailedReasonParams();
            List<String> failedReasonParams = failedReason.get(key);
            Object[] reason = null;
            if(!CollectionUtils.isEmpty(failedReasonParams)){
                reason = failedReasonParams.toArray();
            }
            if(i18nService != null){
                String m = i18nService.getValueFromI18n(value);
                if(!StringUtils.isEmpty(m)){
                    if(reason != null){
                        FormattingTuple ft = MessageFormatter.arrayFormat(m, reason);
                        m = ft.getMessage();
                    }
                    message += ","+ m;
                    break;
                }
            }
            //TODO Alex 等待队列资源分配异常只打印第一条
            break;
        }

    }

    public String getTrackId() {
        return trackId;
    }

    public void setTrackId(String trackId) {
        this.trackId = trackId;
    }
}
