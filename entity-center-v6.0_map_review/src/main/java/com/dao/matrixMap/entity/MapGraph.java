package com.dao.matrixMap.entity;


import com.dao.entity.common.BaseEntity;
import lombok.Data;
import org.springframework.data.annotation.Id;

import java.io.Serializable;

@Data
public class MapGraph extends BaseEntity implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    private String mapId;

    private byte[] mapGraph;

}
