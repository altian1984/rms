package com.dao.resource.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class RandomVariableDTO {
    /**
     * 需要替换的参数
     */
    private List<String> code;

    /**
     * 替换的值
     */
    private List<String> value;

    /**
     * 组的值
     */
    private List<String> groupValue;

    /**
     * 替换的值的类型 （载具类型）
     */
    private String paramType;

    /**
     * 参数类型
     */
    private String type;


}
