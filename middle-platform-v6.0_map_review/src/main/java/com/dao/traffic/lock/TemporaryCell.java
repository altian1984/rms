package com.dao.traffic.lock;

import com.dao.entity.common.BaseEntity;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.mongodb.core.mapping.Document;

/**
 * @author altian
 * @description:
 * @date 2022/5/23 10:56 上午
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Document(collection = "DaoTemporaryCell")
public class TemporaryCell extends BaseEntity {

    private static final long serialVersionUID = 1L;

    private Integer siteId;
    private String vehicleUniqueId;
    private String locationId;

}
