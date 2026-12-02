package com.dao.matrixMap.entity;

import com.dao.common.Program;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * @author：wangrifeng
 * @date: 2020/3/20
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Scope implements Serializable {

    private static final long serialVersionUID = 1L;

    @Program(code = "name",name = "name",desc = "路线名称")
    private String name;

    @Program(code = "code",name = "code",desc = "路线code")
    private String code;

}
