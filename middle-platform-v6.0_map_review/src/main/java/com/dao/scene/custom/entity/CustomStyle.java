package com.dao.scene.custom.entity;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class CustomStyle {

    private String stroke;

    private String strokeWidth;

    private Integer strokeOpacity;
}
