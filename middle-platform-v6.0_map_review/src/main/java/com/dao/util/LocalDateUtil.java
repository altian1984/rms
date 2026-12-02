package com.dao.util;

import org.springframework.util.StringUtils;

import java.text.SimpleDateFormat;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.Date;
import java.util.TimeZone;

/**
 * @author wangrifeng
 * @date 2019/08/05
 */
public class LocalDateUtil {
    /**
     * 获取两个localDateTime的时间差
     *
     * @param startDate
     * @param endDate
     * @return
     */
    public static String getTimeDifference(LocalDateTime startDate, LocalDateTime endDate) {
        StringBuilder timeDifference = new StringBuilder();
        if (startDate != null && endDate != null) {
            Duration duration = Duration.between(startDate, endDate);
            Long seconds = duration.getSeconds() % 60;
            Long minutes = duration.toMinutes();
            if (minutes != 0) {
                timeDifference.append(minutes);
                timeDifference.append("分");
            }
            if (seconds != 0) {
                timeDifference.append(seconds);
                timeDifference.append("秒");
            }
            return timeDifference.toString();
        }
        return null;
    }

    /**
     * 将localDateTime转换为对应的格式输出
     *
     * @param localDateTime
     * @param pattern
     * @param timeZoneId
     * @return
     */
    public static String getZoneTime(LocalDateTime localDateTime, String pattern, String timeZoneId) {
        ZoneId zoneId = ZoneId.systemDefault();
        ZonedDateTime zdt = localDateTime.atZone(zoneId);
        Date date = Date.from(zdt.toInstant());
        SimpleDateFormat simpleDateFormat = new SimpleDateFormat(pattern);

        if (!StringUtils.isEmpty(timeZoneId)) {
            simpleDateFormat.setTimeZone(TimeZone.getTimeZone(timeZoneId));
        }
        return simpleDateFormat.format(date);
    }

}
