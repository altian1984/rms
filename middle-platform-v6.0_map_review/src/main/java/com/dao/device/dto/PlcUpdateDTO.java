package com.dao.device.dto;

import lombok.Data;

import java.util.Map;

@Data
public class PlcUpdateDTO {
    private String plcId;
    private Map<String,Object> params;//当前
}
