package com.dao.scene.custom.entity;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@NoArgsConstructor
@AllArgsConstructor
@Data
public class CustomActionParam {
    /**
     * 动作code
     */
    private String key;

    /**
     *
     * 动作名
     */
    private List<String> value;
}
