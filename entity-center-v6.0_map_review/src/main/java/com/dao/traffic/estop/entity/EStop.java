package com.dao.traffic.estop.entity;


import com.dao.entity.common.BaseEntity;
import com.dao.entity.geometry.BoxType;
import com.dao.entity.geometry.Dimension;
import com.dao.entity.geometry.Position;
import com.dao.entity.lock.LockCell;
import com.dao.entity.lock.Point;
import com.dao.entity.lock.TFCell;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.awt.geom.Point2D;
import java.io.Serializable;
import java.util.List;

/**
 * 急停配置信息
 */
@Document(collection = "DaoEStop")
@Data
@AllArgsConstructor
@NoArgsConstructor
public class EStop extends BaseEntity implements Serializable {

    /**
     * 唯一编码
     */
    @Id
    private String code;

    /**
     * 名称
     */
    private String name;

    /**
     * 组名称
     */
    private String group;

    /**
     * 地图ID
     */
    private String mapId;

    /**
     * 是否是固定暂停区
     */
    private Boolean isFixed = false;

    /**
     * 类型
     */
    private EStopType estopType = EStopType.Area;

    /**
     * 模式
     */
    private EStopMode estopMode = EStopMode.LockPath;

    /**
     * 状态
     */
    private boolean activated = false;

    /**
     * site全局
     */
    private Integer siteId;

    /**
     * 逻辑区
     */
    private String areaCode;

    /**
     * 点位ID
     */
    private String locationId;

    /**
     * 点位X坐标
     */
    private Integer x;

    /**
     * 点位Y坐标
     */
    private Integer y;

    /**
     * 矩形角度
     */
    private Integer angle = 0;

    /**
     * 矩形X方向长度
     */
    private Integer xlength;

    /**
     * 矩形Y方向长度
     */
    private Integer ylength;

    /**
     * 圆形半径
     */
    private Integer r;

    /**
     * 字体大小
     */
    private Integer fontSize;

    /**
     * 是否安全
     */
    private Boolean isSafe = false;

    /**
     * 是否推送状态
     */
    private boolean isSendStopMsg = false;

    /**
     * 急停区域影响的CellIds
     */
    private List<String> eStopLocationIds;

    /**
     * 是否是长期障碍物
     */
    private boolean isObstacle = false;

    public LockCell getLockedCellByEStopType() {
        LockCell lockCell = null;
        if (locationId == null) {
            locationId = "-1";
        }
        if (EStopType.Area.equals(estopType) && (null != locationId && null != x && null != y)) {
            Dimension dimension = new Dimension(xlength/2, xlength/2, ylength/2, ylength/2);
            if (null != xlength && xlength.intValue() > 0 && null != ylength && ylength.intValue() > 0 && angle != null) {
                Position position = new Position(x + xlength/2, y - ylength/2);
                lockCell = new LockCell(dimension, position, angle);
                lockCell.setBoxType(BoxType.Rectangle);
            }
            if (null != r && r.intValue() > 0) {
                Position position = new Position(x, y);
                dimension.setRadius(r);
                lockCell = new LockCell(dimension, position, angle);
                lockCell.setBoxType(BoxType.Circle);
            }
        }
        return lockCell;
    }

    public TFCell getEStopTFCell() {
        if (null != r && r.intValue() > 0) {
            Point point = new Point(x, y);
            TFCell estopTFCell = new TFCell(point, r);
            estopTFCell.setCircle(true);
            estopTFCell.setUniqueId(code);
            return estopTFCell;
        } else {
            Point[] points = {new Point(x, y), new Point(x + xlength, y), new Point(x + xlength, y - ylength), new Point(x, y - ylength)};
            TFCell estopTFCell = new TFCell(points);
            estopTFCell.setCircle(false);
            estopTFCell.setUniqueId(code);
            return estopTFCell;
        }
    }

}
