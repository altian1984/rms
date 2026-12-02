package com.dao.entity.action;

public enum ActionType {

    /**
     * 行驶
      */
    Go,

    /**
     * 打扫
     */
    Sweep,

    /**
     * vehicle旋转 "B":["45"] --小车旋转45度
     */
    Turn,

    /**
     * 托盘旋转 "C":["45"] --托盘旋转45度
     */
    LoadTurn,

    /**
     * 通道（非小车真实动作）
     */
    Tunnel,
    /**
     * (非小车真实动作)
     */
    TunnelMaxSize,

    /**
     * 取
     */
    Fetch,

    PrepareFetch,

    /**
     * 放
     */
    Put,

    PreparePut,

    /**
     * 结束路径（非小车真实动作）
     */
    Finish,

    /**
     * 普通充电
     */
    Charge,

    /**
     * 停止充电
     */
    StopCharge,

    /**
     *  暂停执行
     */
    Pause,
    /**
     *  结束暂停
     */
    StopPause,


    /**
     * 禁止旋转
     */
    ForbidRotate,

    /**
     * 取消禁止旋转
     */
    CancelForbidRotate,

    /**
     * 原地校准
     */
    Calibration,

    /**
     * 禁止重算（非小车真实动作）
     */
    NoReExecute,

    /**
     * 禁止逗留（非小车真实动作）
     */
    NoParking,

    /**
     * 事件（非小车真实动作）
     */
    Event,


    /**
     * 等待
     */
    Wait,

    /**
     * 语音
     */
    Voice,

    /**
     * 进入盘点
     */
    EnterInventory,

    /**
     * 退出盘点
     */
    ExitInventory,

    /**
     * 避让点（非小车真实动作）
     */
    GiveWay,
    /**
     * 开
     */
    Open,
    /**
     * 关
     */
    Close,
    /**
     * 使用给定参数重置（覆盖）AGV的姿势
     */
    InitPosition,
    /**
     * 请求AGV发送新的状态
     */
    StateRequest,
    /**
     * 请求AGV生成并存储日志报告
     */
    LogReport,
    /**
     * 检测目标
     */
    DetectObject,
    /**
     * 定位
     */
    FinePositioning,
    /**
     * 等待手动操作AGV
     * 例如按钮按下、手动装载
     */
    WaitForTrigger,
    /**
     * 取消订单
     */
    CancelOrder,
    /**
     * 请求说明信息
     */
    FactsheetRequest,

    /**
     * 排队
     */
    Line,

    /**
     * 可以入站
     */
    CanArriveStation,

    /**
     * 入站
     */
    ArriveStation,

    /**
     * 出站
     */
    OutStation,

    /**
     * 占位
     */
    PlaceHolder,

    /**
     * 申请电梯
     */
    ApplyElevator,

    /**
     * 扫描
     */
    Scan,

    /**
     * 其他
     */
    Other;
}
