package com.dao.entity.storage;

import com.dao.common.ProgramConstant;
import com.dao.common.Program;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 储位模版
 * @author Jie.Tan
 * @date 2022/4/14 2:16 PM
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Document(collection = "DaoStorageModel")
@Component("StorageModel")
public class StorageModel {
    @Id
    @Program(code = "model",name = "model",desc = "储位模型唯一id")
    String id;

    @Program(code = "code",name = "code",desc = "储位模型code")
    String code; // 模版code
    @Program(code = "name",name = "name",desc = "储位模型名称")
    String name; // 名称
    @Program(code = "description",name = "description",desc = "储位模型描述")
    String description; // 描述
    String storageType;
    @Program(code = "x",name = "x",desc = "宽度",type = ProgramConstant.INTEGER)
    Integer x;
    @Program(code = "z",name = "z",desc = "深度",type = ProgramConstant.INTEGER)
    Integer z;
    @Program(code = "y",name = "y",desc = "高度",type = ProgramConstant.INTEGER)
    Integer y;
    @Program(code = "levels",name = "levels",desc = "层级",type = ProgramConstant.INTEGER)
    Integer levels = 1;

    @Program(code = "supportLoadModels",name = "supportLoadModels",desc = "支持的载具模型",type = ProgramConstant.LIST)
    private List<String> supportLoadModels;

}
