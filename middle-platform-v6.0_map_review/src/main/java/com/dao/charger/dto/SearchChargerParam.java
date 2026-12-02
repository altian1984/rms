package com.dao.charger.dto;

import lombok.Data;

/**
 * 查询充电桩信息
 *
 * @author wallen
 * @date 20210708
 */
@Data
public class SearchChargerParam {
    private String mapId;
    private String name;
}
