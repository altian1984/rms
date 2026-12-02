package com.dao.entity.action;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.CompoundIndexes;
import org.springframework.data.mongodb.core.mapping.Document;

import java.io.Serializable;
import java.util.Map;

@Data
@AllArgsConstructor
@NoArgsConstructor
@CompoundIndexes(
        {
                @CompoundIndex(name = "actionTemplateIndex", def = "{name : 1,code : 1 }")
        })
@Document(collection = "DaoActionTemplate")
public class ActionTemplate implements Serializable {

        private static final long serialVersionUID = 1L;

        @Id
        private String id;

        private String code;

        private String name;

        private String key;

        private Map<String, ActionModel> actionModels;

        /**
         * 倍数
         */
        private Integer coefficient;

}
