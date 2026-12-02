package com.dao.scene.custom.entity;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class TaskActionValue {
    /**
     * 动作
     */
    private String code;
    /**
     * 参数
     */
    private List<String> value;
}
