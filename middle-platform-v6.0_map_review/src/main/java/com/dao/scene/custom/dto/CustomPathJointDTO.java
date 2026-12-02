package com.dao.scene.custom.dto;

import com.dao.matrixMap.entity.logic.Elevator;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class CustomPathJointDTO {

    private String actionCode;

    private String scopeCode;

    private String targetCell;

    private String targetAngle;

    private boolean isEmpty = true;

    private Elevator elevator;
}
