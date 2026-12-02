package com.dao.dto.station;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.io.Serializable;
import java.util.Map;

/**
 * @author wangrifeng
 * @description:
 * @date 2020/05/26
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "DaoAutoTaskConfig")
public class AutoTaskConfig implements Serializable {


    @Id
    private String configId;// siteId + "-" + "mapId"
    private Integer siteId;// siteId + "-" + "mapId"
    private String mapId;// siteId + "-" + "mapId"

    /**
     * 修改时间
     */
    private Long updateTime = System.currentTimeMillis();

    /**
     * 修改人
     */
    private String updatedByUser;


    private Map<String, Object> stationCallDTOMap;


}
