package com.dao.station;

import com.dao.common.Status;
import com.dao.entity.common.BaseEntity;
import lombok.Data;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.io.Serializable;
import java.util.Map;

@Data
@Document(collection = "DaoStationDetail")
public class StationDetail extends BaseEntity implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    private String id;

    private Integer siteId;

    private String mapId;

    private String stationCode;

    private Status status;

    private Map<String,Object> additionalInfo;
}
