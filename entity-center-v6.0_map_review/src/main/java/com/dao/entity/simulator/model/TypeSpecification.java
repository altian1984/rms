package com.dao.entity.simulator.model;

import lombok.Data;

/**
 * 型号规格
 *
 * @author wallen
 * @date 2023/4/26 13:34
 */
@Data
public class TypeSpecification extends ParameterBase {
    private TypeSpecificationValue value;
}
