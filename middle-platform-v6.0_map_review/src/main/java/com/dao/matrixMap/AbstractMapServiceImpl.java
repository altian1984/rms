package com.dao.matrixMap;

import com.dao.dto.base.ResultDTO;
import com.dao.matrixMap.entity.Layout;
import com.dao.matrixMap.entity.MatrixMap;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * @author wallen
 * @date 2023/5/10 14:57
 */
@Slf4j
@Component
public class AbstractMapServiceImpl implements AbstractMapService{
    @Override
    public void noticeMapChanged(Integer siteId) {

    }

    @Override
    public ResultDTO<List<String>> checkMap(MatrixMap matrixMap) {
        return null;
    }

    @Override
    public ResultDTO<List<String>> checkLayout(Layout layout) {
        return null;
    }
}
