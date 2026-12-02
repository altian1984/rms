package com.dao.util;

import com.dao.dto.base.vda5050.VehicleAction;
import com.dao.entity.adapter.ActionTime;
import com.dao.entity.model.VehicleModel;
import org.springframework.util.StringUtils;

import java.util.Map;

/**
 * 小车动作时间工具类（废弃，后续会删除，勿用）
 *
 * @author wallen
 * @date 2024/4/29 15:21
 */
public class VehicleActionTimeUtil {
    /**
     * 获取动作时间
     *
     * @param vehicleModel
     * @param vehicleAction
     * @param vehicleType
     * @return
     * @throws Exception
     */
    public static long getActionTime(VehicleModel vehicleModel, VehicleAction vehicleAction, String vehicleType) throws Exception {
        if (vehicleModel == null || vehicleType == null || StringUtils.isEmpty(vehicleType)) {
            throw new Exception();
        }
        Double time = vehicleModel.getActionTimes().stream().filter(item -> {
            //过滤动作类型
            if (!item.getActionType().equals(vehicleAction.getActionType())) {
                return false;
            }
            if (item.getConditions() != null && !item.getConditions().isEmpty()) {
                if (vehicleAction.getActionParameters() == null || vehicleAction.getActionParameters().isEmpty()) {
                    //时间参数有条件，动作无参数，不匹配
                    return false;
                }
                for (Map.Entry<String, Object> entry : item.getConditions().entrySet()) {
                    long count = vehicleAction.getActionParameters().stream()
                            .filter(s -> s.getKey().equals(entry.getKey()) && s.getValue().equals(entry.getValue())).count();
                    if (count == 0) {
                        //时间条件对应的值和动作参数值不一致，不匹配
                        return false;
                    }
                }
                //如果动作中参数和时间参数中不对应，不匹配
                long count = vehicleAction.getActionParameters().stream().filter(s -> !item.getConditions().containsKey(s.getKey())).count();
                return count == 0;
            } else {
                //时间参数没有条件限制，动作参数有参数，不匹配
                return vehicleAction.getActionParameters() == null || vehicleAction.getActionParameters().isEmpty();
            }
        }).map(ActionTime::getValue).findFirst().orElse(null);
        if (time != null) {
            return (long) (time * 1000);
        }
        throw new Exception();
    }
}
