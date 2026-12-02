package com.dao.external.V2.dto;

import com.dao.matrixMap.entity.Relation;
import lombok.Data;

import java.util.List;

@Data
public class ScopeDTO {
    private String name;
    private String code;
    private String desc;
    private List<String> blockLocationIds;
    private List<Relation> relations;

    public ScopeDTO(String name, String code, String desc, List<String> blockLocationIds, List<Relation> relations) {
        this.name = name;
        this.code = code;
        this.desc = desc;
        this.blockLocationIds = blockLocationIds;
        this.relations = relations;
    }
}
