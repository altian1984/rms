package com.dao.statistic.entity;

import lombok.Data;

@Data
public class TempStatistic {
    private String code;
    private CodeErrorType codeErrorType;
    private String vehicleCode;
    private String offset;
    private Integer count = 1;
    //小车类型
    private String vehicleType;
}
