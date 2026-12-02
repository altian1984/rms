package com.dao.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.io.Serializable;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Document(collection = "DaoModel3D")
public class Model3D implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    private String id;

    private Integer siteId;

    private String name;

    private String description;

    private String model;
}
