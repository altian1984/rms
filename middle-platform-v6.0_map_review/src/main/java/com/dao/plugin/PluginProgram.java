package com.dao.plugin;

import com.dao.entity.common.BaseEntity;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.util.Map;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Document(collection = "DaoPluginProgram")
public class PluginProgram extends BaseEntity {

    @Id
    private String id;

    private Integer siteId;

    private String pluginCode;

    private String programCode;

    private Boolean disabled = true;

    private Boolean isSelect = true;

    private Map<String,Object> additional;
}
