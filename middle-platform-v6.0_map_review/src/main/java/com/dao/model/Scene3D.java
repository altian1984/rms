package com.dao.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.io.Serializable;

/**
 * 3D场景
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "DaoScene3D")
public class Scene3D implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    private String id;

    private Integer siteId;

    private String mapId;

    private Float x;

    private Float y;

    private Float z;

    private Latitude3D scale;

    private Latitude3D rotate;

    private String modelId;

}
