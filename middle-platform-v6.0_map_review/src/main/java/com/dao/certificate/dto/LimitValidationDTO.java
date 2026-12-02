package com.dao.certificate.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@AllArgsConstructor
@NoArgsConstructor
@Data
public class LimitValidationDTO {

    private boolean valid = true;

    private String message = null;

}
