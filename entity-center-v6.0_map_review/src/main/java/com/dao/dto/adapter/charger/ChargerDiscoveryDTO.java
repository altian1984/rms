package com.dao.dto.adapter.charger;

import lombok.Data;

import java.io.Serializable;
import java.util.Map;

/**
 * 充电桩发现
 *
 * @author wallen
 * @date 2022/5/31 16:14
 */
@Data
public class ChargerDiscoveryDTO implements Serializable {
    private static final long serialVersionUID = 1L;
    /**
     * 适配器类型
     */
    private String adapterCode;
    /**
     * 发现方式
     */
    private String typeCode;
    /**
     * 其他参数
     */
    private Map<String, String> parameter;
}
