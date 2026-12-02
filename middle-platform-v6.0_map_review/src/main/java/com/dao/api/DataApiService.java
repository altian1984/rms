package com.dao.api;


import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;

import java.util.List;

/**
 * @author wrf
 * @date 2022/08/03
 */
@Service
@Slf4j
public class DataApiService {

    @Autowired
    private DataApiRepository dataApiRepository;

    public void saveDataApi(DataApi dataApi){
        dataApiRepository.save(dataApi);
    }

    public void batchDeleteApi(List<String> apiId){
        if(!CollectionUtils.isEmpty(apiId)){
            for(String id : apiId){
                dataApiRepository.deleteById(id);
            }
        }
    }

    public List<DataApi> getDataApi(Integer siteId){
        return dataApiRepository.findBySiteId(siteId);
    }
}
