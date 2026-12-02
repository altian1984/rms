package com.dao.charger.dto;

import lombok.Data;

import java.util.List;

/**
 * 充电桩更新
 *
 * @author: Wallen
 * @date: 2022/5/12 17:30
 */
@Data
public class ChargerUpdateDTO {
    /**
     * 更新类型(REGISTER/LOGOUT/ENABLE/DISABLE/CLEAR_ERROR/RELEASE_OCCUPATION)
     */
    private String updateType;
    /**
     * 充电桩ID(必填，注册时只能传一个)
     */
    private List<String> ids;
    /**
     * 绑定的地图充电桩code（注册时必填）
     */
    private String mapChargerCode;
}
