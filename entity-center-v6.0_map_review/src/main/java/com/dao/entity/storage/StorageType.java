package com.dao.entity.storage;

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
@Document(collection = "DaoStorageType")
@Component("StorageType")
public class StorageType extends BaseEntity implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    private String id;

    private Integer siteId;

    private String code;

    //类型名称
    private String name;
    //类型名称翻译
    private String key;
    //描述
    private String desc;
    //描述翻译
    private String descTranslation;

    //前端用
    private String category;

    private List<String> supportLoadTypes;

    private Map<String,Object> additional;

}
