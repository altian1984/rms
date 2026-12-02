package com.dao.util;

import com.dao.common.log.RMSLogService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.util.StringUtils;

import java.text.DateFormat;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.Calendar;
import java.util.Date;
import java.util.TimeZone;

@Slf4j
public class DateUtil {
    /**
     * 标准时间格式
     */
    public static final String NORMAL_DATE_TIME_PATTERN = "yyyy-MM-dd HH:mm:ss";

    public static final String PATTERN_TIMESTAMP = "yyyyMMddHHmmss";

    public static final String NORMAL_DATE_PATTERN = "yyyy-MM-dd";

    /**
     * 小时和分钟格式
     */
    public static final String HOUR_MINUTE_PATTERN = "HH:mm";

    public static final String HOUR_PATTERN = "HH";

    public static String formatDate(Date date, String pattern) {
        DateFormat format = new SimpleDateFormat(pattern);
        return format.format(date);
    }

    public static String formatDate(Date date) {
        return formatDate(date, "yyyy-MM-dd HH:mm:ss SSS");
    }

    public static String getNowTime() {
        return format(System.currentTimeMillis(), NORMAL_DATE_TIME_PATTERN);
    }

    public static String getNowTimeStamp() {
        return format(new Date(), PATTERN_TIMESTAMP);
    }

    /**
     * 解析
     *
     * @param date
     * @param pattern
     * @return
     */
    public static Date parse(String date, String pattern) {
        if (StringUtils.isEmpty(date)) {
            return null;
        }
        SimpleDateFormat format = new SimpleDateFormat(pattern);
        try {
            return format.parse(date);
        } catch (ParseException e) {
            e.printStackTrace();
        }
        return null;
    }

    public static void main(String[] args) {
        long time = System.currentTimeMillis();
        System.out.println(format(time,"yyyy-MM-dd HH:mm:ss SSS"));
    }


    public static String format(Long time, String pattern) {
        if (time == null) {
            return null;
        }
        SimpleDateFormat format = new SimpleDateFormat(pattern);
        return format.format(new Date(time));
    }

    public static String format(LocalDateTime localDateTime, String pattern) {
        DateTimeFormatter dtf2 = DateTimeFormatter.ofPattern(pattern);
        return dtf2.format(localDateTime);
    }

    public static String format(Date date) {
        DateFormat format = new SimpleDateFormat(NORMAL_DATE_TIME_PATTERN);
        return format.format(date);
    }

    /**
     * 格式化
     *
     * @param date
     * @param pattern
     * @return
     */
    public static String format(Date date, String pattern) {
        DateFormat format = new SimpleDateFormat(pattern);
        return format.format(date);
    }

    public static LocalDateTime parseLocalDateTime(String localDateTime, String pattern) {
        DateTimeFormatter dtf2 = DateTimeFormatter.ofPattern(pattern);
        return LocalDateTime.parse(localDateTime, dtf2);
    }

    public static LocalDateTime convertLocalDateTime(String utc) {
        if (StringUtils.isEmpty(utc)) {
            return null;
        }
        Instant instant = Instant.parse(utc);
        //转成系统默认时区的时间
        return LocalDateTime.ofInstant(instant, ZoneId.systemDefault());
    }

    /**
     * 获取对应时区的时间
     *
     * @param date
     * @param pattern
     * @param zoneId
     * @return
     */
    public static String getZoneTime(Date date, String pattern, String zoneId) {
        SimpleDateFormat simpleDateFormat = new SimpleDateFormat(pattern);
        if (!StringUtils.isEmpty(zoneId)) {
            simpleDateFormat.setTimeZone(TimeZone.getTimeZone(zoneId));
        }
        return simpleDateFormat.format(date);
    }

    /**
     * 根据时区转换时间格式
     * @param localDateTime
     * @param zoneId
     * @return
     */
    public static LocalDateTime getLocalDateTimeByTineZone(LocalDateTime localDateTime,String zoneId){
        if (StringUtils.isEmpty(zoneId) || localDateTime == null) {
            return localDateTime;
        }
        try {
            ZoneId oldZone = ZoneId.systemDefault();
            ZoneId newZone = ZoneId.of(zoneId);
            LocalDateTime newDateTime = localDateTime.atZone(oldZone).withZoneSameInstant(newZone).toLocalDateTime();
            return newDateTime;
        }catch (Exception e){
            RMSLogService rmsLogService = new RMSLogService();
            rmsLogService.setLog(log);
            rmsLogService.info(null,"根据时区转换时间格式出错,date:[{}],localDateTime:[{}]",localDateTime,zoneId);
            return localDateTime;
        }

    }

    /**
     * 判断时间是否在范围内
     * @param now
     * @param start
     * @param end
     * @return
     */
    public static boolean isTimeRange(LocalTime now, LocalTime start, LocalTime end){
        if (now==null||start==null||end==null){
            return false;
        }
        boolean timeRange= now.isAfter(start) && now.isBefore(end);
//        log.info("判断时间是否属于时间段,now:[{}],startTime:[{}],endTime:[{}],timeRange:[{}]",now,start,end,timeRange);
        return timeRange;
    }

    // 获得本月第一天0点时间
    public static Date getTimesMonthmorning() {
        Calendar cal = Calendar.getInstance();
        cal.set(cal.get(Calendar.YEAR), cal.get(Calendar.MONDAY), cal.get(Calendar.DAY_OF_MONTH), 0, 0, 0);
        cal.set(Calendar.DAY_OF_MONTH, cal.getActualMinimum(Calendar.DAY_OF_MONTH));
        return cal.getTime();
    }

    // 获得当天0点时间
    public static Date getTimesmorning() {
        Calendar cal = Calendar.getInstance();
        cal.set(Calendar.HOUR_OF_DAY, 0);
        cal.set(Calendar.SECOND, 0);
        cal.set(Calendar.MINUTE, 0);
        cal.set(Calendar.MILLISECOND, 0);
        return cal.getTime();

    }

    /**
     * 获取两个时间点的时间间隔，分钟
     * @param firstTime
     * @param secondTime
     * @return
     */
    public static Long getMinuteBetweenTime(LocalDateTime firstTime, LocalDateTime secondTime) {
        if (null == firstTime || null == secondTime) {
            return 0L;
        }

        return ChronoUnit.MINUTES.between(firstTime, secondTime);
    }

    // 将日期字符串转换为long类型的时间戳
    public static long stringToLong(String dateString) {
        try {
            // 使用SimpleDateFormat解析日期字符串
            SimpleDateFormat sdf = new SimpleDateFormat("yyyyMMdd");
            Date date = sdf.parse(dateString);

            // 使用Date的getTime方法获取时间戳
            return date.getTime();
        } catch (ParseException e) {
            e.printStackTrace();
            return -1L; // 解析失败时返回0
        }
    }

    // 将日期字符串转换为long类型的时间戳
    public static long stringToLong(String dateString,String pattern) {
        try {
            // 使用SimpleDateFormat解析日期字符串
            SimpleDateFormat sdf = new SimpleDateFormat(pattern);
            Date date = sdf.parse(dateString);

            // 使用Date的getTime方法获取时间戳
            return date.getTime();
        } catch (ParseException e) {
            e.printStackTrace();
            return -1L; // 解析失败时返回0
        }
    }

}
