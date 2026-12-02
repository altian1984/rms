package com.dao.program;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Collection;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class ParamAndMethodDTO {

    private Collection<Variable> params;

    private Collection<Variable> supports;

}
