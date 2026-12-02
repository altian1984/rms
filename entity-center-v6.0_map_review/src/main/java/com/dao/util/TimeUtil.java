package com.dao.util;

import com.dao.entity.adapter.ActionTime;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import org.springframework.util.CollectionUtils;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * @author Jie.Tan
 * @date 2024/4/29 14:48
 */
public class TimeUtil {


    public static long getActionTime(List<ActionTime> actionTimeList, String vehicleType, String actionType, Map<String, Object> conditions) {

        if (!CollectionUtils.isEmpty(actionTimeList)) {
            // 1. 根据actionType过滤
            List<ActionTime> actionTimesByActionType = actionTimeList.stream().filter(actionTime -> equalsIgnoreCase(actionType, actionTime.getActionType())).collect(Collectors.toList());

            // 2. 如果此类型有多个配置，选最精确的
            if (actionTimesByActionType.size() > 1) {
                // 2.1 先用vehicleType过滤查找
                List<ActionTime> actionTimesByVehicleType = actionTimesByActionType.stream().filter(actionTime -> equalsIgnoreCase(vehicleType, actionTime.getVehicleType())).collect(Collectors.toList());
                if (actionTimesByVehicleType.size() > 1) {
                    // 如果vehicleType不能确认，最后用conditions来看匹配的条件数，排序，选第一个
                    actionTimesByVehicleType.sort(new Comparator<ActionTime>() {
                        @Override
                        public int compare(ActionTime o1, ActionTime o2) {
                            int c1 = findMapValueEquals(o1.getConditions(), conditions);
                            int c2 = findMapValueEquals(o2.getConditions(), conditions);
                            return c2 - c1;
                        }
                    });

                    return (long) (actionTimesByVehicleType.get(0).getValue() * 1000);
                } else if (actionTimesByVehicleType.size() == 1){
                    return (long) (actionTimesByActionType.get(0).getValue() * 1000);
                }
            }
            // 3. 如果次类型动作只有一个配置，直接用这个配置
            else if (actionTimesByActionType.size() == 1) {
                return (long) (actionTimesByActionType.get(0).getValue() * 1000);
            }
            // 4. 未找到配置，再看下有无Default时间
            else {
                List<ActionTime> defaultTimesByActionType = actionTimeList.stream().filter(actionTime -> equalsIgnoreCase("Default", actionTime.getActionType())).collect(Collectors.toList());

                if (defaultTimesByActionType.size() > 1) {
                    List<ActionTime> actionTimesByVehicleType = defaultTimesByActionType.stream().filter(actionTime -> equalsIgnoreCase(vehicleType, actionTime.getVehicleType())).collect(Collectors.toList());
                    if (actionTimesByVehicleType.size() > 1) {
                        // 如果vehicleType不能确认，最后用conditions来看匹配的条件数，排序，选第一个
                        actionTimesByVehicleType.sort(new Comparator<ActionTime>() {
                            @Override
                            public int compare(ActionTime o1, ActionTime o2) {
                                int c1 = findMapValueEquals(o1.getConditions(), conditions);
                                int c2 = findMapValueEquals(o2.getConditions(), conditions);
                                return c2 - c1;
                            }
                        });
                        return (long) (actionTimesByVehicleType.get(0).getValue() * 1000);
                    } else if (actionTimesByVehicleType.size() == 1){
                        return (long) (defaultTimesByActionType.get(0).getValue() * 1000);
                    }
                }
                else if (defaultTimesByActionType.size() == 1) {
                    return (long) (defaultTimesByActionType.get(0).getValue() * 1000);
                }
            }
        }

        // 兜底默认值
        return 5000;
    }

    public static int findMapValueEquals(Map<String, Object> map1, Map<String, Object> map2) {
        int count = 0;
        if (CollectionUtils.isEmpty(map1) || CollectionUtils.isEmpty(map2)) {
            return count;
        }
        for (String key: map1.keySet()) {
            if (map2.containsKey(key)) {
                 Object o1 = map1.get(key);
                 Object o2 = map2.get(key);
                 if (o1 != null && o2 != null) {
                     if (equalsIgnoreCase(o1.toString(), o2.toString())) {
                         count++;
                     }
                 }
            }
        }
        return count;
    }

    public static boolean equalsIgnoreCase(CharSequence str1, CharSequence str2) {
        if (str1 != null && str2 != null) {
            if (str1 == str2) {
                return true;
            } else {
                return str1.length() == str2.length() && regionMatches(str1, true, 0, str2, 0, str1.length());
            }
        } else {
            return str1 == str2;
        }
    }

    public static boolean regionMatches(CharSequence cs, boolean ignoreCase, int thisStart, CharSequence substring, int start, int length) {
        if (cs instanceof String && substring instanceof String) {
            return ((String)cs).regionMatches(ignoreCase, thisStart, (String)substring, start, length);
        } else {
            int index1 = thisStart;
            int index2 = start;
            int tmpLen = length;
            int srcLen = cs.length() - thisStart;
            int otherLen = substring.length() - start;
            if (thisStart >= 0 && start >= 0 && length >= 0) {
                if (srcLen >= length && otherLen >= length) {
                    while(tmpLen-- > 0) {
                        char c1 = cs.charAt(index1++);
                        char c2 = substring.charAt(index2++);
                        if (c1 != c2) {
                            if (!ignoreCase) {
                                return false;
                            }

                            if (Character.toUpperCase(c1) != Character.toUpperCase(c2) && Character.toLowerCase(c1) != Character.toLowerCase(c2)) {
                                return false;
                            }
                        }
                    }

                    return true;
                } else {
                    return false;
                }
            } else {
                return false;
            }
        }
    }

    public static double getTotalTime(double l, double a, double d, double s) {

        double tAcc = s / a;
        double tDec = s / d;
        double l2 = Math.abs(l);
        double lConst = l2 - (s * s) / (2 * a) - (s * s) / (2 * d);
        if (lConst < 0) {
            tAcc = Math.sqrt(2 * l2 / (a + a * a / d ));
            tDec = Math.sqrt(2 * l2 / (d + d * d / a));
            return tAcc + tDec;
        } else {
            double tConst = lConst / s;
            return tAcc + tConst + tDec;
        }
    }

    public static double getTotalTimeA(double l, double a, double s) {
        double tAcc = s / a;
        double l2 = Math.abs(l);
        double lConst = l2 - (s * s) / (2 * a);
        if (lConst < 0) {
            tAcc = Math.sqrt(2 * l2 / a);
            return tAcc;
        } else {
            double tConst = lConst / s;
            return tAcc + tConst;
        }
    }

    public static double getTotalTimeD(double l, double d, double s) {
        double tDec = s / d;
        double l2 = Math.abs(l);
        double lConst = l2 - (s * s) / (2 * d);
        if (lConst < 0) {
            tDec = Math.sqrt(2 * l2 / (d));
            return tDec;
        } else {
            double tConst = lConst / s;
            return tConst + tDec;
        }
    }

    public static double decelerationDistance(double deceleration, double currentSpeed) {
        return (currentSpeed * currentSpeed) / (2 * deceleration);
    }

    public static double calculateTotalTime(double initialVelocity, double finalVelocity, double acceleration, double deceleration, double distance) {
        // 分别计算加速阶段和减速阶段的时间
        double accelerationDistance = (finalVelocity * finalVelocity - initialVelocity * initialVelocity) / (2 * acceleration);
        double decelerationDistance = distance - accelerationDistance;
        double accelerationTime = (finalVelocity - initialVelocity) / acceleration;
        double decelerationTime = (finalVelocity) / deceleration;

        // 判断是否能达到最终速度
        if (accelerationDistance >= distance) {
            // 未达到最终速度，直接减速至静止
            decelerationTime = Math.sqrt(2 * distance / deceleration);
            return decelerationTime;
        }

        return accelerationTime + decelerationTime;
    }

    public static void main(String[] args) {
        String actinTimeStr = "[{\"actionType\":\"Fetch\",\"value\":9000,\"vehicleType\":\"vda5050-common\",\"conditions\":{}},{\"actionType\":\"Fetch\",\"value\":12000,\"vehicleType\":\"vda5050-common\",\"conditions\":{\"use_pgv\":true}},{\"actionType\":\"Put\",\"value\":9000,\"vehicleType\":\"vda5050-common\",\"conditions\":{}},{\"actionType\":\"Charge\",\"value\":9000,\"vehicleType\":null,\"conditions\":{}},{\"actionType\":\"Default\",\"Default\":5000,\"vehicleType\":null,\"conditions\":{}}]";
        List<ActionTime> actionTimeList = new Gson().fromJson(actinTimeStr, new TypeToken<List<ActionTime>>(){}.getType());
        Map<String, Object> conditions = new HashMap<>();
        conditions.put("use_pgv", true);
        long time = TimeUtil.getActionTime(actionTimeList, "vda5050-common", "Fetch", conditions);
        System.out.println(time);
    }
}
