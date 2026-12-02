package com.dao.charger.repository;

import com.dao.entity.charger.Charger;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 充电桩
 *
 * @author wallen
 * @date 2022/05/13
 */
@Component
public interface ChargerRepository extends MongoRepository<Charger, String> {
    //Charger findBySiteIdAndHardwareId(Integer siteId, Integer hardwareId);

    /**
     * 根据siteId获取充电桩的信息
     * @param siteId
     * @returnx
     */
    List<Charger> findAllBySiteId(Integer siteId);

    /**
     * 根据充电桩的hardwareId和type查询
     * @param siteId
     * @param hardwareId
     * @param type
     * @return
     */
    //Charger findBySiteIdAndHardwareIdAndType(Integer siteId, Integer hardwareId, Integer type);

    /**
     * 根据是否可用及充电桩状态查询
     * @param siteId
     * @param status
     * @param disabled
     * @return
     */
    //List<Charger> findAllBySiteIdAndStatusNotInAndDisabled(Integer siteId, List<ChargerStatus> status, Boolean disabled);

    //List<Charger> findAllByIdIn(List<String> id);

    /**
     * 根据Id查询
     *
     * @param id
     * @return
     */
    Charger findAllById(String id);

    /**
     * 根据siteId和地图充电桩名称查询充电桩
     *
     * @param siteId
     * @param name
     * @return
     */
    //List<Charger> findAllBySiteIdAndName(Integer siteId, String name);

    /**
     * 根据siteId/地图充电桩名称/地图ID查询充电桩
     *
     * @param siteId
     * @param name
     * @param mapId
     * @return
     */
    //List<Charger> findAllBySiteIdAndNameAndMapId(Integer siteId, String name, String mapId);

    /**
     * 根据siteId/地图ID查询充电桩
     *
     * @param siteId
     * @param mapId
     * @return
     */
    //List<Charger> findAllBySiteIdAndMapId(Integer siteId, String mapId);

    /**
     * 根据充电桩类型和地图ID删除充电桩
     *
     * @param siteId
     * @param type
     * @param mapId
     */
    //void deleteBySiteIdAndTypeAndMapId(Integer siteId, Integer type, String mapId);
}
