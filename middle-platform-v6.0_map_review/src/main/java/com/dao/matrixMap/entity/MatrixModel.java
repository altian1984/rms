package com.dao.matrixMap.entity;

import com.dao.entity.common.BaseEntity;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;

import java.util.Map;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class MatrixModel extends BaseEntity {

    @Id
    private String code;

    //翻译key
    private String key;

    private String name;

    private String desc;

    private Map<String,Object> additional;
}
