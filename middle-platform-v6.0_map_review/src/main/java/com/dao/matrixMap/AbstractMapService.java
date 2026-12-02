package com.dao.matrixMap;

import com.dao.dto.base.ResultDTO;
import com.dao.matrixMap.entity.Layout;
import com.dao.matrixMap.entity.MatrixMap;

import java.util.List;

/**
 * 地图抽象方法
 *
 * @author wallen
 * @date 2023/5/10 14:51
 */
public interface AbstractMapService {
    /**
     * 通知地图变化
     *
     * @param siteId
     */
    void noticeMapChanged(Integer siteId);

    ResultDTO<List<String>> checkMap(MatrixMap matrixMap);

    ResultDTO<List<String>> checkLayout(Layout layout);
}
