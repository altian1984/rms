package com.dao.load;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class PDALoadDTO {
    private String loadCode;

    private String loadSpecificationCode;

    private Integer loadAngle;

    private String storageCode;

    private String storageType;

    private String storageModelCode;
}
