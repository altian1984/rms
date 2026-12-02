package com.dao.scene.custom.dto;

import com.dao.resource.entity.AppointResource;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class CustomEndDTO {

    private List<AppointResource> loadBackZone;

    private List<AppointResource> backZone;
}
