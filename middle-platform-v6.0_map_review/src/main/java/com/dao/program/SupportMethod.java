package com.dao.program;

import com.dao.common.ProgramConstant;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class SupportMethod{

    private String code;

    private String name;

    private String desc;

    private String type = ProgramConstant.PROPERTY;

    private Boolean isRequired = false;

    private List<SupportParam> needParams;

    private SupportParam returnParam;
}