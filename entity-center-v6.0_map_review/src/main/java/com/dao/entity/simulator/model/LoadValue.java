package com.dao.entity.simulator.model;

import lombok.Data;

/**
 * 载具
 *
 * @author wallen
 * @date 2023/4/26 14:01
 */
@Data
public class LoadValue {
    /**
     * 载具类型
     */
    private ParameterStringModel loadTypeCode;
    /**
     * 最大载重
     */
    private ParameterFloat maxLoadMass;
    /**
     * 载具尺寸
     */
    private Dimension dimension;
    /**
     * 取货时间
     */
    private ParameterFloatFormula pickTime;
    /**
     * 放货时间
     */
    private ParameterFloatFormula dropTime;
    /**
     * 载具位置
     */
    private LoadPosition loadPosition;

    /**
     * 载具类型
     *
     * @return
     */
    public String getLoadTypeCodeValue() {
        if(this.getLoadTypeCode() == null || this.getLoadTypeCode().getValue() == null) {
            return null;
        }
        return this.getLoadTypeCode().getValue().getValue();
    }
    public String getLoadTypeCodeName() {
        if(this.getLoadTypeCode() == null || this.getLoadTypeCode().getValue() == null) {
            return null;
        }
        return this.getLoadTypeCode().getValue().getName();
    }

    /**
     * 最小高度
     *
     * @return
     */
    public Float getHeight() {
        if (this.getDimension() == null || this.getDimension().getValue() == null
                || this.getDimension().getValue().getHeight() == null) {
            return null;
        }
        return this.getDimension().getValue().getHeight().getValue();
    }

    /**
     * 宽
     *
     * @return
     */
    public Float getWidth() {
        if (this.getDimension() == null || this.getDimension().getValue() == null
                || this.getDimension().getValue().getWidth() == null) {
            return null;
        }
        return this.getDimension().getValue().getWidth().getValue();
    }

    /**
     * 长
     *
     * @return
     */
    public Float getLength() {
        if (this.getDimension() == null || this.getDimension().getValue() == null
                || this.getDimension().getValue().getLength() == null) {
            return null;
        }
        return this.getDimension().getValue().getLength().getValue();
    }
}
