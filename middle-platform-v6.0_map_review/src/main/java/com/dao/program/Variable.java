package com.dao.program;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class Variable {
    private String code;
    private String name;
    private String type;
    private String desc;
    private List<SupportMethod> supportMethods;

}
