package com.dao.scene.custom.dto;

import com.dao.resource.entity.AppointResource;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class CustomActionDTO {

    private AppointResource params;

    private AppointResource preParams;

    private Integer loadAngle;

    private Integer operateAngle;

    private Integer speed;
}
