package com.dao.load;

import com.dao.entity.load.Load;
import com.dao.entity.load.LoadSpecification;
import com.dao.entity.load.LoadType;

import java.util.List;

public interface LoadInterface {

    LoadType saveLoadType(LoadType loadType);

    void deleteLoadType(LoadType loadType);

    LoadSpecification saveLoadSpecification(Integer siteId,Object loadSpecification);

    void deleteLoadSpecification(List<String> ids);

    List<Load> saveLoads(List<Load> loadList);

    void deleteLoadById(List<String> ids);
}
