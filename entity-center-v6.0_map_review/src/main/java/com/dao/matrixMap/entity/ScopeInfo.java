package com.dao.matrixMap.entity;

import com.dao.common.ProgramConstant;
import com.dao.common.Program;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Transient;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.stereotype.Component;

import java.io.Serializable;
import java.util.List;
import java.util.Map;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Document(collection = "DaoMapScope")
@Component("ScopeInfo")
public class ScopeInfo implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    private String id;

    @Program(code = "name",name = "name",desc = "路线名称")
    private String name;

    @Program(code = "code",name = "code",desc = "路线code")
    private String code;

    @Program(code = "desc",name = "desc",desc = "路线描述")
    private String desc;

    private String mapId;

    @Program(code = "waitLocationIds",name = "waitLocationIds",desc = "接任务点",type = ProgramConstant.LIST)
    private List<String> waitLocationIds;

    @Program(code = "followLocationIds",name = "followLocationIds",desc = "跟车点",type = ProgramConstant.LIST)
    private List<String> followLocationIds;

    @Program(code = "blockLocationIds",name = "blockLocationIds",desc = "block点",type = ProgramConstant.LIST)
    private List<String> blockLocationIds;

    @Program(code = "nonStopCell",name = "nonStopCell",desc = "不可逗留点",type = ProgramConstant.OBJECT)
    private NoStopCell nonStopCell;

    /**
     * 点位间的关系map结构 wcs独有
     */
    private Map<String, Relation> relationMap;


    /**
     * 点位间的关系map结构 wcs独有
     */
    @Transient
    private Map<String, Map<String,List<Relation>>> cellRelationMap;

    /**
     * 门禁巷道
     */
    @Program(code = "tunnels",name = "tunnels",desc = "tunnel数组,门禁通道",type = ProgramConstant.LIST)
    private List<Tunnel> tunnels;

    //地图编程
    @Program(code = "programing",name = "programing",desc = "地图编程",type = ProgramConstant.OBJECT)
    private Programming programing;

    /**
     * 旋转点位
     */
    @Program(code = "turnLocationIds",name = "turnLocationIds",desc = "旋转点位",type = ProgramConstant.LIST)
    private List<String> turnLocationIds;

    public static String createId(String mapId,String code){
        return mapId+"-"+code;
    }
}
