package com.dao.common.general;

/**
 * connectionState
 *
 * @author wallen
 * @date 2022/11/22 16:39
 */
public class GeneralConnectionStateConstant {
    /**
     * connection between AGV and broker is active.
     */
    public static final String ONLINE = "ONLINE";
    /**
     * connection between AGV and broker has gone offline in a coordinated way.
     */
    public static final String OFFLINE = "OFFLINE";
    /**
     * The connection between AGV and broker has unexpectedly ended.
     */
    public static final String CONNECTIONBROKEN = "CONNECTIONBROKEN";
}
