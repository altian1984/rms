package com.dao.common;

import com.dao.translate.I18nService;
import com.dao.util.SpringUtil;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.helpers.FormattingTuple;
import org.slf4j.helpers.MessageFormatter;

import java.util.ArrayList;
import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class ResultDTO {

    /**
     * 订单状态返回
     * SUCCESS-成功
     * FAILED-失败
     */
    private String status;

    /**
     * 失败code
     */
    private String failedCode;

    /**
     * 失败信息
     */
    private String failedMessage;

    /**
     * 失败内容
     */
    private List<String> failedParams;

    public void setResponse(String status, String failedCode, String failedMessage, Object... arguments){
        this.status = status;
        this.failedCode = failedCode;
        I18nService i18nService = SpringUtil.getBean(I18nService.class);
        List<String> params = new ArrayList<>();
        String message = failedMessage;
        if(i18nService != null){
            message = i18nService.getValueFromI18n(message);
            for (Object object : arguments){
                if (object instanceof List){
                    for (Object obj : (List<?>)object){
                        String valueFromI18n = i18nService.getValueFromI18n(obj.toString());
                        params.add(valueFromI18n);
                    }
                }
                if (object instanceof String){
                    String valueFromI18n = i18nService.getValueFromI18n(object.toString());
                    params.add(valueFromI18n);
                }
            }
        }
        if (StringUtils.isNotEmpty(message)) {
            FormattingTuple ft = MessageFormatter.arrayFormat(message, params.toArray());
            message = ft.getMessage();
        }
        this.failedMessage = message;
        this.failedParams = params;
    }
}
