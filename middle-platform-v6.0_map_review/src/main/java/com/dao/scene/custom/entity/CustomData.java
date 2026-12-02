package com.dao.scene.custom.entity;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class CustomData {

    private String label;

    private String name;

    private Boolean deletable = false;

    private String step;
}
