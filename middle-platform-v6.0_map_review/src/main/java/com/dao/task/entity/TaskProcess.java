package com.dao.task.entity;

public enum TaskProcess {

    SUBMIT("TASK.INFO.ADD"),

    PREPARE("TASK.RESOURCE.LOCK"),

    EXECUTE("TASK.PATH.BUILD"),

    TRAFFIC("TASK.TRAFFIC.LOCK"),

    TRAFFIC_CANCELLING("TASK.TRAFFIC.CANCELLING"),

    TRAFFIC_CANCELLED("TASK.TRAFFIC.CANCELLED"),

    TRAFFIC_FINISHED("TASK.TRAFFIC.FINISHED"),

    FINISH("TASK.INFO.FINISH"),

    WAIT("TASK.INFO.WAIT"),

    CANCELLING("TASK.INFO.CANCELLING"),

    CANCELLED("TASK.INFO.CANCELLD"),

    REEXECUTED("TASK.INFO.REEXECUTED"),

    CBS_REEXECUTED("TASK.INFO.CBS_REEXECUTED");




    private String translate;


    TaskProcess(String translate){
        this.translate = translate;
    }
    public String getName(){
        return translate+".NAME";
    }

    public String getDesc(){
        return translate+".DESC";
    }
}
