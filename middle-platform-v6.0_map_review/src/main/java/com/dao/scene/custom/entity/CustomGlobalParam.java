package com.dao.scene.custom.entity;

import com.dao.dto.base.vda5050.ValueDataType;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

@NoArgsConstructor
@AllArgsConstructor
@Data
public class CustomGlobalParam implements Serializable {

    private static final long serialVersionUID = 1L;

    private String key;

    private String label;

    private String name;

    private String desc;

    private boolean open = false;

    private boolean readonly = true;

    private Object value;

    private ValueDataType valueDataType;
}
