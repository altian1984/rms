package com.dao.common.general;

/**
 * @author wallen
 * @date 2022/11/24 15:20
 */
public enum GeneralActionStatusEnum {
    /**
     * Action was received by AGV but the node where it triggers was not yet reached or the edge where it is active was not yet entered.
     * WAITING: waiting for the trigger (passing the mode, entering the edge)
     */
    WAITING,
    /**
     * Action was triggered, preparatory measures are initiated
     */
    INITIALIZING,
    RUNNING,
    /**
     * The action is finished. A result is reported via the resultDescription
     */
    FINISHED,
    /**
     * Action could not be finished for whatever reason
     */
    FAILED,
    /**
     * The action is paused because of a pause instantAction or external trigger (pause button on AGV)
     */
    PAUSED
}
