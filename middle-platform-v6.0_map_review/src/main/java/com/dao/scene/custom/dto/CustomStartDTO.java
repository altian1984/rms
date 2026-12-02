package com.dao.scene.custom.dto;

import com.dao.resource.entity.AppointResource;
import com.dao.scene.custom.entity.CustomLimit;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class CustomStartDTO {

   private AppointResource vehicle;

   private CustomLimit vehicleLimit;

   private Boolean appointVehicle;
}
