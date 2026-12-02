package com.dao.entity.load;

import com.dao.entity.common.BaseEntity;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.stereotype.Component;

import java.io.Serializable;
import java.util.List;
import java.util.Map;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Document(collection = "DaoLoadType")
@Component("LoadType")
public class LoadType extends BaseEntity implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    private String id;
    //类型code
    private String code;
    //类型名称
    private String name;
    //类型名称翻译
    private String nameTranslation;
    //描述
    private String desc;
    //描述翻译
    private String descTranslation;

    private Integer siteId;

    //前端用
    private String category;

    private List<String> scene;

    private Map<String,Object> additional;

}
