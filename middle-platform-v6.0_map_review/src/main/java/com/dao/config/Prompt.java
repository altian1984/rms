package com.dao.config;

import com.dao.entity.common.BaseEntity;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.io.Serializable;
import java.util.Map;

/**
 * 页面提示小感叹号
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Document(collection = "DaoPrompt")
public class Prompt extends BaseEntity implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    private String key;

    private Map<String,String> content;
}
