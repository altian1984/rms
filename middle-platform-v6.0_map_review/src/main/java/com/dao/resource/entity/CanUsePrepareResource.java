package com.dao.resource.entity;

import com.dao.entity.load.Load;
import com.dao.entity.storage.Storage;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class CanUsePrepareResource {

    private Map<String, Load> canUseLoad;

    private Map<String, Storage> canUseGroundStorage;
}
