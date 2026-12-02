package com.dao.entity.path;

/**
 * @author wangrifeng
 * @description:
 * @date 2020/09/16
 */
public enum TaskStatus {

    /**
     * 新建
     */
    New("New"),

    /**
     * 执行中
     */
    Executing("Executing"),

    /**
     * 申请重新计算执行中
     */
    AskReExecuting("AskReExecuting"),

    /**
     * 重新计算执行中
     */
    ReExecuting("ReExecuting"),

    /**
     * 重新load路径中
     */
    ReLoading("ReLoading"),

    /**
     * 重新load路径中
     */
    ReLoad("ReLoad"),

    /**
     *取消中
     */
    Cancel("Cancel"),

    /**
     *取消中
     */
    Cancelling("Cancelling"),

    /**
     *已取消
     */
    Cancelled("Cancelled"),

    /**
     *暂停
     */
    Pause("Pause"),

    /**
     * 停止
     */
    Stop("Stop"),


    Charging("charging"),

    /**
     * 准备执行状态
     */
    Prepare("Prepare"),

    /**
     * 等待命令状态
     */
    Wait("Wait"),

    /**
     * 异常
     */
    Error("Error"),

    /**
     * 完成
     */
    Finished("Finished");


    private String code;

    private TaskStatus(String _code) {
        this.code = _code;
    }

    public String getCode() {
        return code;
    }

    @Override
    public String toString() {
        return this.code;
    }

    /**
     * 检查是否任务执行状态
     *
     * @param taskStatus
     * @return
     */
    public static boolean checkExecuteStatus(TaskStatus taskStatus){
        if (taskStatus.equals(Executing)){
            return true;
        }
        return false;
    }
}
