package com.dao.mapc.model;

import com.dao.matrixMap.dto.AStarPathDTO;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * @author Jie.Tan
 * @date 2025/3/31 13:56
 */
@Data
@NoArgsConstructor
public class VehicleNewPathModel {

    AStarPathDTO aStarPathDTO; // 新算的路径
    long createTime; // 创建时间

}
