package com.dao.orderpool;

import com.dao.entity.path.TaskStatus;
import com.dao.load.ContainerDTO;
import com.dao.translate.I18nService;
import com.dao.util.SpringUtil;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.apache.commons.lang3.StringUtils;
import org.bson.types.ObjectId;
import org.slf4j.helpers.FormattingTuple;
import org.slf4j.helpers.MessageFormatter;
import org.springframework.util.CollectionUtils;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class LoadOrderDTO {

    /**
     * 客户的订单编码，只做关联查询用，不查重 非必填
     */
    private String customOrderCode;

    /**
     * 订单模式，对应不同流程， 非必填,默认普通模式
     */
    private String mode;

    /**
     * 订单载具
     */
    private List<Object> orderLoads;

    /**
     * 自定义任务编码
     */
    //搬运自定义任务
    private String customTaskCode;

    /**
     * 批次号
     */
    //批次号
    private Long batchNumber;

    /**
     * 批次内顺序，小的执行完才可以执行大的， 非必填
     */
    //批次排序
    private Long batchSortNumber;


    /**
     * 依赖批次 非必填
     */
    //依赖批次
    private Long depBatchNumber;

    /**
     * 订单截止时间，尽最大努力在此时间前完成任务 timestamp 非必填
     */
    //订单截止时间
    private Long cutOffTime;

    /**
     * 优先级，尽量优先执行, 非必填
     */
    //订单优先级
    private Integer priority = 5;

    private String appointVehicle;

    private Object requestParam;

    /**
     * 订单状态返回code
     */
    //订单接口返回code 0-成功 -1-失败
    private String code;

    /**
     * 订单状态返回信息
     */
    //订单接口返回信息
    private String message;

    public void setResponse(String code,String message,Object... arguments){
        this.code = code;
        //message = i18nService.getValueFromI18n(message);
        I18nService i18nService = SpringUtil.getBean(I18nService.class);
        List<String> params = new ArrayList<>();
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
        this.message = message;
    }
}
