package com.dao.common.general;

/**
 * @author wallen
 * @date 2022/11/24 15:33
 */
public enum GeneralErrorLevelEnum {
    /**
     * WARNING: AGV is ready to start (e.g. maintenance cycle expiration warning).
     */
     WARNING,
    /**
     * FATAL: AGV is not in running condition, user intervention required (e.g. laser scanner is contaminated)
     */
     FATAL
}
