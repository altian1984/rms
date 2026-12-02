package com.dao.entity.simulator.model;

import com.dao.dto.simulator.general.factsheet.GeneralSpeedParameter;
import lombok.Data;

import java.util.List;
import java.util.stream.Collectors;

/**
 * 车辆模型
 *
 * @author wallen
 * @date 2023/4/26 11:48
 */
@Data
public class VehicleModelValue extends ParameterBase {
    /**
     * 车型
     */
    private ParameterStringModel agvClass;
    /**
     * 版本号
     */
    private ParameterString agvVersion;
    /**
     * 实时消息时间间隔/ms
     */
    private ParameterInteger realTimeMessageInterval;
    /**
     * 型号规格
     */
    private TypeSpecification typeSpecification;
    /**
     * 小车行走参数
     */
    private PhysicalParameter physicalParameters;
    /**
     * 小车速度参数
     */
    private SpeedParameter speedParameters;
    /**
     * 支持的动作
     */
    private SupportAction supportAction;
    /**
     * 载具
     */
    private Load load;

    /**
     * 车型
     *
     * @return
     */
    public String getAgvClassValue() {
        if (this.getAgvClass() == null || this.getAgvClass().getValue() == null) {
            return null;
        }
        return this.getAgvClass().getValue().getValue();
    }

    /**
     * 运动方式
     *
     * @return
     */
    public String getKinematic() {
        if (this.getTypeSpecification() == null || this.getTypeSpecification().getValue() == null
                || this.getTypeSpecification().getValue().getAgvKinematic() == null
                || this.getTypeSpecification().getValue().getAgvKinematic().getValue() == null) {
            return null;
        }
        return this.getTypeSpecification().getValue().getAgvKinematic().getValue().getValue();
    }

    /**
     * 最大载重
     *
     * @return
     */
    public Float getMaxLoadMass() {
        if (this.getTypeSpecification() == null || this.getTypeSpecification().getValue() == null
                || this.getTypeSpecification().getValue().getMaxLoadMass() == null) {
            return null;
        }
        return this.getTypeSpecification().getValue().getMaxLoadMass().getValue();
    }

    /**
     * 定位方式
     *
     * @return
     */
    public List<String> getLocalizationTypes() {
        if (this.getTypeSpecification() == null || this.getTypeSpecification().getValue() == null
                || this.getTypeSpecification().getValue().getLocalizationType() == null
                || this.getTypeSpecification().getValue().getLocalizationType().getValue() == null) {
            return null;
        }
        return this.getTypeSpecification().getValue().getLocalizationType().getValue().stream()
                .map(ParameterString::getValue).collect(Collectors.toList());
    }

    /**
     * 导航类型
     *
     * @return
     */
    public List<String> getNavigationTypes() {
        if (this.getTypeSpecification() == null || this.getTypeSpecification().getValue() == null
                || this.getTypeSpecification().getValue().getNavigationType() == null
                || this.getTypeSpecification().getValue().getNavigationType().getValue() == null) {
            return null;
        }
        return this.getTypeSpecification().getValue().getNavigationType().getValue().stream()
                .map(ParameterString::getValue).collect(Collectors.toList());
    }

    /**
     * 操作模式
     *
     * @return
     */
    public String getOperatingMode() {
        if (this.getTypeSpecification() == null || this.getTypeSpecification().getValue() == null
                || this.getTypeSpecification().getValue().getOperatingMode() == null
                || this.getTypeSpecification().getValue().getOperatingMode().getValue() == null) {
            return null;
        }
        return this.getTypeSpecification().getValue().getOperatingMode().getValue().getValue();
    }

    /**
     * 电池电压
     *
     * @return
     */
    public Float getBatteryVoltage() {
        if (this.getTypeSpecification() == null || this.getTypeSpecification().getValue() == null
                || this.getTypeSpecification().getValue().getBatteryVoltage() == null) {
            return null;
        }
        return this.getTypeSpecification().getValue().getBatteryVoltage().getValue();
    }

    /**
     * 最小高度
     *
     * @return
     */
    public Float getHeightMini() {
        if (this.getPhysicalParameters() == null || this.getPhysicalParameters().getValue() == null
                || this.getPhysicalParameters().getValue().getHeightMini() == null) {
            return null;
        }
        return this.getPhysicalParameters().getValue().getHeightMini().getValue();

    }

    /**
     * 宽
     *
     * @return
     */
    public Float getWidth() {
        if (this.getPhysicalParameters() == null || this.getPhysicalParameters().getValue() == null
                || this.getPhysicalParameters().getValue().getWidth() == null) {
            return null;
        }
        return this.getPhysicalParameters().getValue().getWidth().getValue();
    }

    /**
     * 长
     *
     * @return
     */
    public Float getLength() {
        if (this.getPhysicalParameters() == null || this.getPhysicalParameters().getValue() == null
                || this.getPhysicalParameters().getValue().getLength() == null) {
            return null;
        }
        return this.getPhysicalParameters().getValue().getLength().getValue();
    }

    /**
     * 前进速度
     *
     * @return
     */
    public Float getForwardSpeed() {
        if (this.getPhysicalParameters() == null || this.getPhysicalParameters().getValue() == null
                || this.getPhysicalParameters().getValue().getForwardSpeed() == null) {
            return null;
        }
        return this.getPhysicalParameters().getValue().getForwardSpeed().getValue();
    }

    /**
     * 前进曲线行走速度
     *
     * @return
     */
    public Float getForwardCurveSpeed() {
        if (this.getPhysicalParameters() == null || this.getPhysicalParameters().getValue() == null
                || this.getPhysicalParameters().getValue().getForwardCurveSpeed() == null) {
            return null;
        }
        return this.getPhysicalParameters().getValue().getForwardCurveSpeed().getValue();
    }

    /**
     * 前进加速度
     *
     * @return
     */
    public Float getForwardAcceleration() {
        if (this.getPhysicalParameters() == null || this.getPhysicalParameters().getValue() == null
                || this.getPhysicalParameters().getValue().getForwardAcceleration() == null) {
            return null;
        }
        return this.getPhysicalParameters().getValue().getForwardAcceleration().getValue();
    }

    /**
     * 倒退速度
     *
     * @return
     */
    public Float getBackwardSpeed() {
        if (this.getPhysicalParameters() == null || this.getPhysicalParameters().getValue() == null
                || this.getPhysicalParameters().getValue().getBackwardSpeed() == null) {
            return null;
        }
        return this.getPhysicalParameters().getValue().getBackwardSpeed().getValue();
    }

    /**
     * 倒退曲线行走速度
     *
     * @return
     */
    public Float getBackwardCurveSpeed() {
        if (this.getPhysicalParameters() == null || this.getPhysicalParameters().getValue() == null
                || this.getPhysicalParameters().getValue().getBackwardCurveSpeed() == null) {
            return null;
        }
        return this.getPhysicalParameters().getValue().getBackwardCurveSpeed().getValue();
    }

    /**
     * 倒退加速度
     *
     * @return
     */
    public Float getBackwardAcceleration() {
        if (this.getPhysicalParameters() == null || this.getPhysicalParameters().getValue() == null
                || this.getPhysicalParameters().getValue().getBackwardAcceleration() == null) {
            return null;
        }
        return this.getPhysicalParameters().getValue().getBackwardAcceleration().getValue();
    }

    /**
     * 原地旋转速度
     *
     * @return
     */
    public Float getTurningAngleSpeed() {
        if (this.getPhysicalParameters() == null || this.getPhysicalParameters().getValue() == null
                || this.getPhysicalParameters().getValue().getTurningAngleSpeed() == null) {
            return null;
        }
        return this.getPhysicalParameters().getValue().getTurningAngleSpeed().getValue();
        
    }

    /**
     * 获取重车速度
     *
     * @return
     */
    public GeneralSpeedParameter getHeavySpeed() {
        GeneralSpeedParameter heavySpeed = new GeneralSpeedParameter();
        if (this.getSpeedParameters() == null || this.getSpeedParameters().getValue() == null
                || this.getSpeedParameters().getValue().getHeavy() == null
                || this.getSpeedParameters().getValue().getHeavy().getValue() == null) {
            return heavySpeed;
        }
        SpeedParameterValue heavy = this.getSpeedParameters().getValue().getHeavy().getValue();
        heavySpeed.setForwardSpeed(heavy.getForwardSpeed().getValue());
        heavySpeed.setForwardCurveSpeed(heavy.getForwardCurveSpeed().getValue());
        heavySpeed.setForwardAcceleration(heavy.getForwardAcceleration().getValue());
        heavySpeed.setBackwardSpeed(heavy.getBackwardSpeed().getValue());
        heavySpeed.setBackwardCurveSpeed(heavy.getBackwardCurveSpeed().getValue());
        heavySpeed.setBackwardAcceleration(heavy.getBackwardAcceleration().getValue());
        return heavySpeed;
    }

    /**
     * 获取空车速度
     *
     * @return
     */
    public GeneralSpeedParameter getEmptySpeed() {
        GeneralSpeedParameter emptySpeed = new GeneralSpeedParameter();
        if (this.getSpeedParameters() == null || this.getSpeedParameters().getValue() == null
                || this.getSpeedParameters().getValue().getEmpty() == null
                || this.getSpeedParameters().getValue().getEmpty().getValue() == null) {
            return emptySpeed;
        }
        SpeedParameterValue empty = this.getSpeedParameters().getValue().getEmpty().getValue();
        emptySpeed.setForwardSpeed(empty.getForwardSpeed().getValue());
        emptySpeed.setForwardCurveSpeed(empty.getForwardCurveSpeed().getValue());
        emptySpeed.setForwardAcceleration(empty.getForwardAcceleration().getValue());
        emptySpeed.setBackwardSpeed(empty.getBackwardSpeed().getValue());
        emptySpeed.setBackwardCurveSpeed(empty.getBackwardCurveSpeed().getValue());
        emptySpeed.setBackwardAcceleration(empty.getBackwardAcceleration().getValue());
        return emptySpeed;
    }
}
