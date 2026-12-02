package com.dao.memory;

import com.dao.matrixMap.dto.CachedSiteMapDTO;
import com.dao.matrixMap.entity.MatrixMap;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;

import java.util.Map;
import com.dao.util.NullSafeConcurrentMap;

@Slf4j
@Data
public class MapMemory {

    /**
     * 激活地图
     */
    public static Map<Integer, CachedSiteMapDTO> cachedSiteMapDTOMap = new NullSafeConcurrentMap<>();

    /**
     * 激活地图的md5值
     */
    public static Map<Integer, String> siteMapMd5 = new NullSafeConcurrentMap<>();

    /**
     * 子地图
     */
    public static Map<String, MatrixMap> matrixMaps = new NullSafeConcurrentMap<>();

}
