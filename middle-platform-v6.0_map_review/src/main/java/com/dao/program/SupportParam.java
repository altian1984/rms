package com.dao.program;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class SupportParam{

    private String code;

    private String name;

    private String type;

    private String desc;

    private Boolean isRequired = false;
}
