package com.dao.template.entity;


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

/**
 * @author：wangrifeng
 * @date: 2020/4/27
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Document(collection = "DaoTemplate")
@Component("FormTemplate")
public class FormTemplate extends BaseEntity implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    private String templateId;

    private Integer siteId;

    private String system;

    private List<Tab> tabs;

    private List<Tab> uiTabs;

    private Map<String,Object> keyValue;

    private String vehicleType;

}
