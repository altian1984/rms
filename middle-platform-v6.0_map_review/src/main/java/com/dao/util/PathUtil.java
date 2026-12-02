package com.dao.util;

import com.dao.mapc.AStarShortestPath;
import com.dao.mapf.pojo.map.Line;
import com.dao.matrixMap.dto.AStarPathDTO;
import com.dao.matrixMap.entity.Cell;
import com.dao.matrixMap.entity.Layout;
import com.dao.matrixMap.entity.SysCell;
import com.dao.traffic.PathActionTask;

import java.util.List;

/**
 * @author Mireille
 * @date 2025 07
 */
public class PathUtil {

    // 给起始点、目标点， 查询路径
    public static AStarPathDTO getPath(String startPoint, String endPoint, AStarShortestPath aStarShortestPath, Layout layout, String matrixMapId) {

        SysCell currentCell = layout.getSysCellMap().get(startPoint);
        SysCell endCell = layout.getSysCellMap().get(endPoint);
        Cell sourceCell = currentCell.getCellMap().get(matrixMapId);
        Cell targetCell = endCell.getCellMap().get(matrixMapId);

        return aStarShortestPath.getPath(sourceCell, targetCell, null);
    }

    // 要把AStarPathDTO组装成PathActionTask
    public static PathActionTask getPathActionTask(AStarPathDTO aStarPathDTO) {
        PathActionTask pathActionTask = new PathActionTask();



        return pathActionTask;
    }



}
