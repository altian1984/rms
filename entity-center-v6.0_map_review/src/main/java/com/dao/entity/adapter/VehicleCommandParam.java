package com.dao.entity.adapter;

import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * @author Jie.Tan
 * @date 2024/9/30 16:48
 */
@Data
@NoArgsConstructor
public class VehicleCommandParam {
    String key;
    String label;
    String desc;
    String type;
}
