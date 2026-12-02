package com.dao.vehicle.service;

import com.dao.entity.adapter.AdapterScript;
import com.dao.vehicle.repository.AdapterScriptRepository;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.util.CollectionUtils;

import java.util.List;

/**
 * @author Jie.Tan
 * @date 2024/12/5 17:42
 */
@Component
public class AdapterScriptService {

    @Autowired
    AdapterScriptRepository adapterScriptRepository;

    public void batchAddAdapterScript(List<AdapterScript> adapterScripts) {
        adapterScriptRepository.saveAll(adapterScripts);
    }

    public void updateAdapterScript(AdapterScript adapterScript) {

        List<AdapterScript> adapterScripts = adapterScriptRepository.findAllByVehicleTypeAndCode(adapterScript.getVehicleType(), adapterScript.getCode());
        if (!CollectionUtils.isEmpty(adapterScripts)) {
            adapterScripts.forEach(script -> {
                if (!StringUtils.equals(script.getContent(), adapterScript.getContent())) {
                    script.setContent(adapterScript.getContent());
                    script.setUpdateTime(System.currentTimeMillis());
                }
            });
            adapterScriptRepository.saveAll(adapterScripts);
        } else {
            adapterScript.setUpdateTime(System.currentTimeMillis());
            adapterScriptRepository.save(adapterScript);
        }
    }

    public List<AdapterScript> findAllByVehicleType(String vehicleType) {
        return adapterScriptRepository.findAllByVehicleType(vehicleType);
    }

    public List<AdapterScript> findAllByVehicleTypeAndCode(String vehicleType, String code) {
        return adapterScriptRepository.findAllByVehicleTypeAndCode(vehicleType, code);
    }

}
