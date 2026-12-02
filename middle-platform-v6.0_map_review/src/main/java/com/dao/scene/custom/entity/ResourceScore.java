package com.dao.scene.custom.entity;


import com.dao.matrixMap.entity.SysCell;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class ResourceScore {

    private String item;

    private double score = 0;

    private SysCell itemCell;
}
