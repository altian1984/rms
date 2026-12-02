package com.dao.load;

import lombok.Data;

import java.util.List;

/**
 * @author qianl
 * @description: 推送载具状态至地图监控
 * @date 2022/6/23
 */

@Data
public class MonitorLoadDTO {

    /**
     *载具Id
     */
    private String id;

    /**
     * 载具code
     */
    private String loadCode;

    /**
     * 载具角度，现为角度 0, 90, 180, 270  地图上方为0
     */
    private Integer angle;

    /**
     * 所在位置
     */
    private String locationId;

    private String ac;

    /**
     * 载具长度
     */
    private Integer h;

    /**
     * 载具宽度
     */
    private Integer w;
    /**
     * 小车id
     */
    private String vId;
    /**
     * 小车类型
     */
    private String vt;
    /**
     * 载具类型
     */
    private String lt;

    /**
     * 载具满载率
     */
    private Float f;

    /**
     * 载具规格code（规格里面取载具图标模板）
     */
    private String tm;

    private String storageUniqueId;

    private Integer siteId;

    //载具名称
    private String name;

    //是否可用
    private Boolean disabled = false;

    //载具规格code
    private String loadSpecificationCode;

    private String type;//loadTypeCode

    private String typeName;

    //分组 当前载具属于哪个分组
    private List<String> groups;

    private String loadStatus;

    //显示当前载具所在的 资源组
//    private List<ResourceGroup> resourceGroups;

}
