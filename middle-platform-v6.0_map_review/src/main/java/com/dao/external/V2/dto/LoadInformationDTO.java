package com.dao.external.V2.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
public class LoadInformationDTO {
    /**
     * 载具类型
     */
    private String loadType;
    /**
     * 载具类型名称
     */
    private String loadTypeName;

    /**
     * 载具编码
     */
    private String loadCode;

    /**
     * 载具长
     */
    private int length;

    /**
     * 载具宽
     */
    private int width;

    /**
     * 载具高
     */
    private int height;

    /**
     * 储位编码
     */
    private String storageCode;

    /**
     * 当前位置
     */
    private String locationCode;

    /**
     * 当前角度
     */
    private Integer angle;

    /**
     * 载具状态
     */
    private Boolean disabled;

    /**
     * 当前载具属于哪个分组
     */
    private List<String> resourceGroups;

    /**
     * 创建时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    protected LocalDateTime createTime;

    /**
     * 更新时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    protected LocalDateTime updateTime;

}
