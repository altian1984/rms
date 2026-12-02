package com.dao.external.V2.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import javax.validation.constraints.NotBlank;
import java.util.Map;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class CustomTaskDTO {
    /**
     * 自定义任务编码
     */
    private String customCode;

    /**
     * 客户订单号
     */
    private String customOrderCode;
    /**
     * 参数
     */
    @NotBlank
    private Map<String,Object> params;
}
