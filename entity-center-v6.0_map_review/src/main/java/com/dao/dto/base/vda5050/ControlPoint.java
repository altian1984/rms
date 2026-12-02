package com.dao.dto.base.vda5050;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * @author Jie.Tan
 * @date 2022/4/1 5:18 PM
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ControlPoint {
    Float x;
    Float y;
    Float weight;
}
