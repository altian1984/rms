package com.dao.traffic.dto;

import com.dao.util.Constant;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * @author：altian
 * @date: 2020/7/30
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class MarkedRelation {

    public Integer sequenceId;

    public String locationId;

    public String avoidLocationId;

    public String giveWayLocationId;

    public String nextLocationId;

    public String lastLocationId;

    public String giveWayRelation;

    public Boolean isTargetCell = false;

    /**
     * 获取标记路径的key
     *
     * @return
     */
    public String getNextRelation() {
        StringBuffer stringBuffer = new StringBuffer();
        stringBuffer.append(this.locationId);
        stringBuffer.append(Constant.HYPHEN);
        stringBuffer.append(this.nextLocationId);
        return stringBuffer.toString();
    }

    /**
     * 获取标记路径的key
     *
     * @return
     */
    public String getNextConflictRelation() {
        StringBuffer stringBuffer = new StringBuffer();
        stringBuffer.append(this.nextLocationId);
        stringBuffer.append(Constant.HYPHEN);
        stringBuffer.append(this.locationId);
        return stringBuffer.toString();
    }

    /**
     * 获取标记路径的key
     *
     * @return
     */
    public String getBeforeRelation() {
        StringBuffer stringBuffer = new StringBuffer();
        stringBuffer.append(this.lastLocationId);
        stringBuffer.append(Constant.HYPHEN);
        stringBuffer.append(this.locationId);
        return stringBuffer.toString();
    }

    /**
     * 获取标记路径的key
     *
     * @return
     */
    public String getBeforeConflictRelation() {
        StringBuffer stringBuffer = new StringBuffer();
        stringBuffer.append(this.locationId);
        stringBuffer.append(Constant.HYPHEN);
        stringBuffer.append(this.lastLocationId);
        return stringBuffer.toString();
    }
}
