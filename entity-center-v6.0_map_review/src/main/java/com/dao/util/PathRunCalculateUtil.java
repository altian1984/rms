package com.dao.util;

import com.dao.dto.PathRunCalculateDTO;

/**
 * @author Wallen
 * @date 2024/10/23 14:24
 */
public class PathRunCalculateUtil {
    /**
     * 计算速度时间和距离
     * <p>
     * 参数定义：
     * 加减速度maxAcceleration，减速度maxDeceleration，假定一直加速的达到最大速度topSpeed，
     * 小车初始速度startSpeed，终点速度endSpeedLimit，线上限速edgeSpeedLimit，总距离canRunDistance
     * <p>
     * 功能分析：
     * <p>
     * 情况1：起始速度大于等于线上限速
     * 小车肯定是先减速，再按照线上限速行驶，最后再减速到线终点速度
     * 简单公式推理：
     * 第一段减速距离：（startSpeed - edgeSpeedLimit）*（startSpeed+edgeSpeedLimit）/ maxDeceleration / 2 = decelerationDistance1
     * 第二段减速距离：（edgeSpeedLimit - endSpeedLimit）*（startSpeed+endSpeedLimit）/ maxDeceleration / 2 = decelerationDistance2
     * <p>
     * 情况2：起始速度小于线上限速
     * 小车在接下来已经release的路径中，一定是先加速（可能已经是最大速度，加速0）再减速到限速；可以判断这段路径中是否达到过最大速度，然后分段算距离和速度；
     * 按照小车由当前速度一直加速然后直接减速到终点速度计算，如果最大速度大于设定的最大速度，那么小车执行速度为三段（加速，以最大速度匀速，减速到终点速度）
     * 否则小车速度为2段（加速，减速到终点速度）然后按分段判断，时间间隔内走到哪
     * 简单公式推理：
     * 公式：(startSpeed + topSpeed) * (topSpeed - startSpeed) / maxAcceleration / 2 + (endSpeedLimit + topSpeed) * (topSpeed - endSpeedLimit) / maxDeceleration / 2 = canRunDistance
     * 结果：topSpeed * topSpeed = (2 * maxAcceleration * maxDeceleration * canRunDistance + maxDeceleration * startSpeed * startSpeed + maxAcceleration * endSpeedLimit * endSpeedLimit) / (maxAcceleration + maxDeceleration)
     *
     * @param canRunDistance      可行走距离
     * @param timeLimit           时间限制
     * @param startSpeed          起始速度
     * @param edgeSpeedLimit      线上限速
     * @param endSpeedLimit       终点限速
     * @param maxAcceleration     最大加速度
     * @param maxDeceleration     最大减速度
     * @param forceDecelerateFlag 终点是否需要强制减速到终点速度（如果距离不够匀减速，是否忽略减速度设置，强制减到终点限速）
     * @return
     */
    public static PathRunCalculateDTO calculateSpeedTimeAndDistance(double canRunDistance, double timeLimit,
                                                              double startSpeed, double edgeSpeedLimit,
                                                              double endSpeedLimit, double maxAcceleration,
                                                              double maxDeceleration, boolean forceDecelerateFlag) {
        if (endSpeedLimit > edgeSpeedLimit) {
            //终点限速不能大于线上限速
            endSpeedLimit = edgeSpeedLimit;
        }
        double endSpeed;
        double timeCost;
        double runDistance;
        //情况1：起始速度大于等于线上限速
        if (startSpeed >= edgeSpeedLimit) {
            //第一段减速距离
            double decelerationDistance1 = (startSpeed - edgeSpeedLimit) * (startSpeed + edgeSpeedLimit) / maxDeceleration / 2;
            //第二段减速距离
            double decelerationDistance2 = (edgeSpeedLimit - endSpeedLimit) * (endSpeedLimit + edgeSpeedLimit) / maxDeceleration / 2;
            if (canRunDistance < decelerationDistance1 + decelerationDistance2) {
                //只有减速的情况
                return calculateOnlyDeceleration(canRunDistance, timeLimit, startSpeed, endSpeedLimit, maxDeceleration, forceDecelerateFlag);
            } else {
                //匀速距离
                double edgeSpeedLimitDistance = canRunDistance - decelerationDistance1 - decelerationDistance2;
                //匀速时间段
                double edgeSpeedLimitTime = edgeSpeedLimitDistance / edgeSpeedLimit;
                //第一段减速时间
                double decelerationTime1 = (startSpeed - edgeSpeedLimit) / maxDeceleration;
                //第二段减速时间
                double decelerationTime2 = (edgeSpeedLimit - endSpeedLimit) / maxDeceleration;
                if (timeLimit <= decelerationTime1) {
                    //当前时间段只在第一段减速
                    endSpeed = startSpeed - maxDeceleration * timeLimit;
                    runDistance = (endSpeed + startSpeed) * timeLimit / 2;
                    return new PathRunCalculateDTO(runDistance, endSpeed, timeLimit);
                } else if (timeLimit <= (decelerationTime1 + edgeSpeedLimitTime)) {
                    //跑到中间匀速区
                    runDistance = decelerationDistance1 + (timeLimit - decelerationTime1) * edgeSpeedLimit;
                    return new PathRunCalculateDTO(runDistance, edgeSpeedLimit, timeLimit);
                } else if (timeLimit <= (decelerationTime1 + edgeSpeedLimitTime + decelerationTime2)) {
                    //跑到最后一段减速
                    endSpeed = edgeSpeedLimit - maxDeceleration * (timeLimit - decelerationTime1 - edgeSpeedLimitTime);
                    runDistance = decelerationDistance1 + edgeSpeedLimitDistance
                            + (endSpeed + edgeSpeedLimit) * (timeLimit - decelerationTime1 - edgeSpeedLimitTime) / 2;
                    return new PathRunCalculateDTO(runDistance, endSpeed, timeLimit);
                } else {
                    //跑完当前区域，还有剩余时间
                    timeCost = (decelerationTime1 + edgeSpeedLimitTime + decelerationTime2);
                    return new PathRunCalculateDTO(canRunDistance, endSpeedLimit, timeCost);
                }
            }
        } else {
            double topSpeed = Math.sqrt((2 * maxAcceleration * maxDeceleration * canRunDistance
                    + maxDeceleration * startSpeed * startSpeed + maxAcceleration * endSpeedLimit * endSpeedLimit)
                    / (maxAcceleration + maxDeceleration));
            if (topSpeed < startSpeed) {
                //先匀速在减速
                //减速距离
                double decelerateDistance = (startSpeed + endSpeedLimit) * (startSpeed - endSpeedLimit) / maxDeceleration / 2;
                if (decelerateDistance > canRunDistance) {
                    //只有减速的情况
                    return calculateOnlyDeceleration(canRunDistance, timeLimit, startSpeed, endSpeedLimit, maxDeceleration, forceDecelerateFlag);
                } else {
                    //匀速
                    double startSpeedDistance = canRunDistance - decelerateDistance;
                    //匀速用时
                    double startSpeedTime = startSpeedDistance / startSpeed;
                    if (startSpeedTime >= timeLimit) {
                        //限定时间内一直在匀速
                        return new PathRunCalculateDTO(startSpeed * timeLimit, startSpeed, timeLimit);
                    } else if ((startSpeed - endSpeedLimit) / maxDeceleration > (timeLimit - startSpeedTime)) {
                        //减速过程中，未减速完成
                        endSpeed = startSpeed - maxDeceleration * (timeLimit - startSpeedTime);
                        runDistance = startSpeedDistance + (startSpeed + endSpeed) * (timeLimit - startSpeedTime) / 2;
                        return new PathRunCalculateDTO(runDistance, endSpeed, timeLimit);
                    } else {
                        //减速完成，还有剩余时间
                        timeCost = (startSpeed - endSpeedLimit) / maxDeceleration;
                        return new PathRunCalculateDTO(canRunDistance, endSpeedLimit, timeCost + startSpeedTime);
                    }
                }
            } else if (topSpeed > edgeSpeedLimit) {
                //三段（加速，以最大速度匀速，减速到终点速度）
                //加速时间
                double accelerateTime = (edgeSpeedLimit - startSpeed) / maxAcceleration;
                if (accelerateTime >= timeLimit) {
                    //时间段内一直在加速
                    endSpeed = startSpeed + timeLimit * maxAcceleration;
                    runDistance = (endSpeed + startSpeed) * timeLimit / 2;
                    return new PathRunCalculateDTO(runDistance, endSpeed, timeLimit);
                } else {
                    //判断加速完，再执行之后，是否走到减速部分
                    //加速距离
                    double accelerateDistance = (edgeSpeedLimit + startSpeed) * (edgeSpeedLimit - startSpeed) / maxAcceleration / 2;
                    //减速距离
                    double decelerateDistance = (edgeSpeedLimit + endSpeedLimit) * (edgeSpeedLimit - endSpeedLimit) / maxDeceleration / 2;
                    //匀速距离
                    double maxSpeedDistance = canRunDistance - decelerateDistance - accelerateDistance;

                    if ((timeLimit - accelerateTime) * edgeSpeedLimit > maxSpeedDistance) {
                        //最大速度行驶完，还要减速
                        //剩余减速行驶的时间段
                        double decelerateTime = (timeLimit - accelerateTime) - maxSpeedDistance / edgeSpeedLimit;
                        //要先匀速再减速
                        if (decelerateTime * maxDeceleration + endSpeedLimit > edgeSpeedLimit) {
                            // 剩余时间减速到终点速度还有剩余
                            timeCost = accelerateTime + maxSpeedDistance / edgeSpeedLimit + (edgeSpeedLimit - endSpeedLimit) / maxDeceleration;
                            return new PathRunCalculateDTO(canRunDistance, endSpeedLimit, timeCost);
                        } else {
                            //最终一直再减速中
                            endSpeed = edgeSpeedLimit - maxDeceleration * decelerateTime;
                            runDistance = accelerateDistance + maxSpeedDistance
                                    + (edgeSpeedLimit + endSpeed) * decelerateTime / 2;
                            return new PathRunCalculateDTO(runDistance, endSpeed, timeLimit);
                        }
                    } else {
                        //匀速
                        runDistance = accelerateDistance + (timeLimit - accelerateTime) * edgeSpeedLimit;
                        return new PathRunCalculateDTO(runDistance, edgeSpeedLimit, timeLimit);
                    }
                }
            } else {
                //2段（加速，减速到终点速度）
                //加速时间
                double accelerateTime = (topSpeed - startSpeed) / maxAcceleration;
                if (accelerateTime >= timeLimit) {
                    //时间段内一直在加速
                    endSpeed = startSpeed + timeLimit * maxAcceleration;
                    runDistance = (endSpeed + startSpeed) * timeLimit / 2;
                    return new PathRunCalculateDTO(runDistance, endSpeed, timeLimit);
                } else {
                    //先加速再减速
                    //减速时间
                    double decelerateTime = (topSpeed - endSpeedLimit) / maxDeceleration;
                    if (decelerateTime + accelerateTime <= timeLimit) {
                        //时间间隔内走完可行走全部路程
                        //小车直接更新到最后一个点上
                        return new PathRunCalculateDTO(canRunDistance, endSpeedLimit, decelerateTime + accelerateTime);
                    } else {
                        //先加速再减速
                        endSpeed = topSpeed - (timeLimit - accelerateTime) * maxDeceleration;
                        runDistance = (topSpeed + startSpeed) * accelerateTime / 2
                                + (topSpeed + endSpeed) * (timeLimit - accelerateTime) / 2;
                        return new PathRunCalculateDTO(runDistance, endSpeed, timeLimit);
                    }
                }
            }
        }
    }

    /**
     * 只有减速的情况
     *
     * @param canRunDistance      可行走距离
     * @param timeLimit           时间限制
     * @param startSpeed          起始速度
     * @param endSpeedLimit       终点限速
     * @param maxDeceleration     最大减速度
     * @param forceDecelerateFlag 终点是否需要强制减速到终点速度（如果距离不够匀减速，是否忽略减速度设置，强制减到终点限速）
     * @return
     */
    private static PathRunCalculateDTO calculateOnlyDeceleration(double canRunDistance, double timeLimit,
                                                                 double startSpeed, double endSpeedLimit,
                                                                 double maxDeceleration, boolean forceDecelerateFlag) {
        //按照给定参数，减速距离大于给定距离，要么无视减速度强制减速，要么无视终点限速，按照减速度尽可能减速
        double endSpeed;
        double realDeceleration = maxDeceleration;
        double finalEndSpeed    = endSpeedLimit;

        if (forceDecelerateFlag) {
            //无视减速度强制减速
            realDeceleration = (startSpeed - endSpeedLimit) * (startSpeed + endSpeedLimit) / canRunDistance / 2;
        } else {
            //不需要强制减速，就一直减速，参数：t用时，
            // 公式：(startSpeed + finalEndSpeed) * t / 2 = canRunDistance, startSpeed - maxDeceleration * t = finalEndSpeed
            finalEndSpeed = Math.sqrt(startSpeed * startSpeed - 2 * maxDeceleration * canRunDistance);
        }
        double distanceTimeCost = (startSpeed - finalEndSpeed) / realDeceleration;
        if (distanceTimeCost <= timeLimit) {
            //限时内跑到终点
            return new PathRunCalculateDTO(canRunDistance, finalEndSpeed, distanceTimeCost);
        } else {
            //限时内未跑到终点
            endSpeed = startSpeed - timeLimit * realDeceleration;
            return new PathRunCalculateDTO((startSpeed + endSpeed) * timeLimit / 2, endSpeed, timeLimit);
        }
    }

    public static void main(String[] args) {
        PathRunCalculateDTO pathRunCalculateDTO = calculateSpeedTimeAndDistance(4.5, 2,
                2, 3, 1, 1, 2, true);
        System.out.println(pathRunCalculateDTO);
    }
}
