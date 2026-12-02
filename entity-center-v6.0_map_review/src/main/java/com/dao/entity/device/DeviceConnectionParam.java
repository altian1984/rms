package com.dao.entity.device;

import com.dao.dto.base.vda5050.ValueDataType;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Transient;

import java.util.Map;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class DeviceConnectionParam {

    String key;
    String value;
    ValueDataType valueDataType;
    String description;
    @Transient
    Boolean isReadOnly = false;
    @Transient
    String name; //前段用，名称
    String code;
    Boolean isRequired = true;
    //下拉框key是code或者id，value是name
    Map<String, String> options;

    public DeviceConnectionParam(String key, String value, ValueDataType valueDataType, String code) {
        this.key = key;
        this.value = value;
        this.valueDataType = valueDataType;
        this.code = code;
    }
}
