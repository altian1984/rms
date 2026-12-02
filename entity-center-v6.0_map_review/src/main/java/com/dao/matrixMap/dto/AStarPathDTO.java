package com.dao.matrixMap.dto;


import com.dao.common.ProgramConstant;
import com.dao.common.Program;
import com.dao.matrixMap.entity.Relation;
import lombok.Data;
import org.springframework.util.CollectionUtils;

import java.io.Serializable;
import java.util.List;

@Data
public class AStarPathDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    public AStarPathDTO(List<String> pathLocationIds, List<Relation> relations) {
        this.pathLocationIds = pathLocationIds;
        this.relations = relations;
    }

    @Program(code = "pathCellIds",name = "pathCellIds",desc = "路径点位",type = ProgramConstant.LIST)
    private List<String> pathLocationIds;
    @Program(code = "relations",name = "relations",desc = "relation数组",type = ProgramConstant.LIST)
    private List<Relation> relations;
    @Program(code = "cbsSolutionId",name = "cbsSolutionId",desc = "cbsSolutionId",type = ProgramConstant.STRING)
    private String cbsSolutionId;

    public List<String> getPathLocationIds() {
        return pathLocationIds;
    }

    public void setPathLocationIdIds(List<String> pathLocationIds) {
        this.pathLocationIds = pathLocationIds;
    }

    public List<Relation> getRelations() {
        return relations;
    }

    public Relation getRelationsByIndex(int index) {
        if (CollectionUtils.isEmpty(relations)) {
            return null;
        } else {
            return relations.get(index);
        }
    }

    public void setRelations(List<Relation> relations) {
        this.relations = relations;
    }
}
