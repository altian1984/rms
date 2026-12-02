package com.dao.vehicle.entity;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.dao.interceptor.UserThreadLocalManager;
import com.dao.util.DateUtil;
import lombok.Data;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.IndexDirection;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * @author qianl
 * @description:
 * @date 2022-07-06
 */
@Document(collection = "DaoVehicleFileTask")
@Data
public class VehicleFileTask implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 任务Id
     */
    @Id
    private String fileTaskId;

    /**
     * 区域id
     */
    private Integer siteId;

    /**
     * 小车id
     */
    private String vehicleCode;

    /**
     * 文件类型
     */
    private VehicleFileTaskType vehicleFileTaskType;

    /**
     * 当前固件名称
     */
    private String firmwareName;

    /**
     * 固件版本号
     */
    private String versionNumber;

    /**
     * 下载日志名称
     */
    private String downLoadLogName;

    /**
     * 文件下载和上传进度
     */
    private Integer fileProgress;

    /**
     * 文件状态
     */
    private String fileStatus;//0：成功，1：升级中或下载中或上传中，2：失败

    /**
     * 创建用户名
     */
    private String createdByUser = UserThreadLocalManager.getUserName();

    /**
     * 创建时间
     */
    @JsonFormat(pattern = DateUtil.NORMAL_DATE_TIME_PATTERN)
    @Indexed(name="fileTaskCreateTime",direction =  IndexDirection.DESCENDING)
    private LocalDateTime createTime = LocalDateTime.now();

    /**
     * 修改用户名
     */
    private String updatedByUser;

    /**
     * 修改时间
     */
    @JsonFormat(pattern = DateUtil.NORMAL_DATE_TIME_PATTERN)
    private LocalDateTime updateTime = LocalDateTime.now();

    /**
     * 小车类型
     */
    private String vehicleType;

    /**
     * 小车规格
     */
    private String vehicleModel;



}
