package com.dao.common;

import java.util.UUID;

public class TrackIdManager {
    private static ThreadLocal<String> trackIdHolder = new ThreadLocal<>();

    public static String getTrackId() {
        if (trackIdHolder.get() == null) {
            trackIdHolder.set(UUID.randomUUID().toString());
        }
        return trackIdHolder.get();
    }

    /**
     * 接口调用可能是复用的线程，线程开始的时候，需要重新设置下UUID
     */
    public static void reset() {
        trackIdHolder.set(UUID.randomUUID().toString());
    }
}
