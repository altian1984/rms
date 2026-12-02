package com.dao.dto.base.vda5050;

/**
 * @author Jie.Tan
 * @date 2022/4/1 4:55 PM
 */
public enum ValueDataType {
    /**
     * number	整型数字
     * float	浮点数字
     * string	文字
     * boolean	布尔
     * list	数组
     * object	结构体
     * function	方法
     * map	Map
     * select	单选	options: {PUT:"放"，FETCH:"取"}
     * selects	多选（支持手输）	options: {PUT:"放"，FETCH:"取"}
     * selectCell	选单个点位
     * selectCells	选多个点位	defaultValue:[]
     * selectRoute	选单个箭头
     * selectRoutes	选多个箭头	defaultValue:[]
     */
    NUMBER, INTEGER, FLOAT, STRING, OBJECT, ARRAY, BOOLEAN,LIST,FUNCTION,MAP,SELECT,SELECTS,SELECTCELL,SELECTCELLS,SELECTROUTE,SELECTROUTES;
}
