package com.dao.dto.adapter.charger;

import com.dao.entity.charger.ChargerAdapterType;
import lombok.Data;

import java.util.List;
import java.util.Map;

/**
 * 充电适配器登陆
 *
 * @author: Wallen
 * @date: 2022/5/9 11:49
 */
@Data
public class ChargerAdapterLoginDTO {
    private String code;
    private String key;
    private String name;
    private String description;
    /**
     * 支持的厂商和型号
     */
    private List<ChargerAdapterType> chargerAdapterTypes;
    /**
     * 支持的小车
     */
    private List<String> vehicleTypes;
    /**
     * 上次在线时间
     */
    private Long lastOnlineTime;
    /**
     * 加入时间
     */
    private Long addedTime;
    private Map<String, String> otherInfo;
}
