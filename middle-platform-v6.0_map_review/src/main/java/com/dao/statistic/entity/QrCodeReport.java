package com.dao.statistic.entity;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.dao.util.DateUtil;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.CompoundIndexes;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;

@Document(collection = "DaoQrCodeReport")
@Data
@AllArgsConstructor
@NoArgsConstructor
@CompoundIndexes(
        {
                @CompoundIndex(name = "QrCodeStatisticIndexs", def = "{siteId : 1, period : 1,createTime : -1, codeType : 1,code : 1,agvId : 1,robotType : 1}")
        })
public class QrCodeReport {
    private static final long serialVersionUID = 1L;
    @Id
    private String id;

    private Integer siteId;
    //二维码记录类型
    private QrCodeType qrCodeType;
    //二维码code
    private String code;
    //小车 记录存在 根据code 记录和根据小车记录 两者不同时存在
    private String vehicleCode;
    //期间 如 数据结构key '2022-01-18 24:00' 用作展示统计数据
    private String period;
    //小车类型
    private String vehicleType;
    //轻微偏移
    private long slightDeviation;
    //一般偏移
    private long generalDeviation;
    //严重偏移
    private long seriousDeviation;
    //丢码次数
    private long throwCodeNum;
    //错码次数
    private long errorCodeNum;
    //轻微偏移车数
    private long slightDeviationAMR;
    //一般偏移车数
    private long generalDeviationAMR;
    //严重偏移车数
    private long seriousDeviationAMR;
    //丢码车数
    private long dropoutNumAMR;
    //错码车数
    private long errorNumAMR;
    //偏移码数
    private long deviationCode;
    //丢码码数
    private long dropoutCode;
    //错码码数
    private long errorCode;

    @JsonFormat(pattern = DateUtil.NORMAL_DATE_TIME_PATTERN)
    private LocalDateTime startTime;

    @JsonFormat(pattern = DateUtil.NORMAL_DATE_TIME_PATTERN)
    private LocalDateTime endTime;

    @JsonFormat(pattern = DateUtil.NORMAL_DATE_TIME_PATTERN)
    private LocalDateTime createTime;

    @JsonFormat(pattern = DateUtil.NORMAL_DATE_TIME_PATTERN)
    private LocalDateTime queryTime;
}
