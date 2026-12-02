package com.dao.resource.entity;

import com.dao.entity.resource.ResourceType;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class VariableValue {
    /**
     * 变量名称
     */
    private String variableName;

    /**
     * 变量类型(固定fixed或者随机random)
     */
    private String type;

    /**
     * 变量值的类型（小车/小车组。。。）
     */
    private ResourceType variableType;

    /**
     * 变量值
     */
    private List<String> variableValue;

    /**
     * 值类型（小车类型，储位类型，载具类型）
     */
    private String variableValueType;

    /**
     * 触发快捷任务使用
     */
    private Object value;

    /**
     * 触发快捷任务使用-接口参数类型（string/integer）
     */
    private String valueType;

}
