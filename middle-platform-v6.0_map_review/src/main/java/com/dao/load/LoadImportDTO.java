package com.dao.load;

import com.dao.entity.load.Load;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Collection;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class LoadImportDTO {

    String type;

    Collection<Load> importLoads;

    Collection<Load> importConflictLoads;

    Collection<Load> systemLoads;
}
