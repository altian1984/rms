package com.dao.sysaction.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "DaoDeviceStatus")
public class DeviceStatusEntity {
    @Id
    private String cellId;

    private DeviceStatusDTO deviceStatusDTO;
}
