package com.dao.common.general;

/**
 * path planning types supported by the AGV, sorted by priority.
 * @author wallen
 * @date 2022/11/22 18:48
 */
public class GeneralNavigationTypeConstant {
    /**
     * PHYSICAL_LINE_GUIDED: No path planning, AGV follows physical installed paths
     */
    public final static String PHYSICAL_LINE_GUIDED = "PHYSICAL_LINE_GUIDED";
    /**
     * VIRTUAL_LINE_GUIDED: AGV goes fixed (virtual) paths
     */
    public final static String VIRTUAL_LINE_GUIDED = "VIRTUAL_LINE_GUIDED";
    /**
     * AUTONOMOUS: AGV plans its path autonomously
     */
    public final static String AUTONOMOUS = "AUTONOMOUS";
}
