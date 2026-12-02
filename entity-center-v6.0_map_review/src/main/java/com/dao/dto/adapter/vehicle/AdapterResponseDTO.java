package com.dao.dto.adapter.vehicle;

import lombok.Data;

import java.util.Map;

/**
 * @author Jie.Tan
 * @date 2022/4/18 7:42 PM
 */
@Data
public class AdapterResponseDTO {

    int code;
    String message;
    Map<String, String> data;
}
