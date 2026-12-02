package com.dao.entity.model;

import com.dao.entity.geometry.GeoModel;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.io.Serializable;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Document(collection = "DaoFrockModel")
public class FixTureModel implements Serializable {
    private static final long serialVersionUID = 1L;

    @Id
    private String code;

    private String name;

    /**
     * 图标
     */
    private String icon;

    /**
     * 物理模型
     */
    private GeoModel geoModel;
}