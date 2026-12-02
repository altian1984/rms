package com.dao.common.general;

/**
 * allowed scopes for using action type
 *
 * @author wallen
 * @date 2022/11/23 16:44
 */
public enum GeneralActionScopeEnum {
    /**
     * INSTANT: usable as instantAction.
     */
    INSTANT,
    /**
     * NODE: usable on nodes.
     */
    NODE,
    /**
     * EDGE: usable on edges.
     */
    EDGE
}
