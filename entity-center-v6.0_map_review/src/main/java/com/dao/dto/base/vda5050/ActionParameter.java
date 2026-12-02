package com.dao.dto.base.vda5050;

import com.dao.common.ProgramConstant;
import com.dao.common.Program;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Transient;

import java.io.Serializable;
import java.util.Map;

/**
 * @author Jie.Tan
 * @date 2022/4/1 4:54 PM
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ActionParameter implements Serializable {

    private static final long serialVersionUID = 1L;

    @Program(code = "uniqueId",name = "uniqueId",desc = "动作参数id")
    String uniqueId;
    @Program(code = "key",name = "key",desc = "动作参数key")
    String key;
    @Program(code = "value",name = "value",desc = "动作参数value")
    String value;
    ValueDataType valueDataType;
    @Program(code = "description",name = "description",desc = "动作参数描述")
    String description;
    Boolean isOptional = true;
    @Transient
    Boolean isReadOnly = false;
    Boolean useDefault = true;
    Boolean isDefault = true;
    /**
     * 地图编程中，添加动作，当前参数是否可见
     */
    @Transient
    Boolean isVisible = true;
    Boolean isSupportVariable = false; //是否支持变量
    @Program(code = "name",name = "name",desc = "动作参数名称")
    String name; //前段用，名称
    @Program(code = "code",name = "code",desc = "动作参数code")
    String code;
    //下拉框key是code或者id，value是name
    @Program(code = "options",name = "options",desc = "动作参数附加信息",type = ProgramConstant.MAP)
    Map<String, String> options;

    public ActionParameter(String uniqueId, String key, String value, ValueDataType valueDataType, String code) {
        this.key = key;
        this.value = value;
        this.valueDataType = valueDataType;
        this.code = code;
        this.uniqueId = uniqueId;
    }

    public ActionParameter(String key, String value) {
        this.key = key;
        this.value = value;
        this.valueDataType = ValueDataType.STRING;
        this.description = key;
        this.code = key;
    }

    public ActionParameter(String code, String value, String description) {
        this.code = code;
        this.value = value;
        this.description = description;
    }
}
