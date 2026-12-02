package com.dao.entity.geometry;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 构成空间的因素
 * @author Jie.Tan
 * @date 2022/3/11 3:56 PM
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class Dimension {
    // 平面
    private int front; // 前方
    private int rear; // 后方
    private int right; // 右方
    private int left; // 左方

    private int radius; //旋转半径

    // 立体
    private int height; // 高度

    /**
     * 简单的场景，不需要用height。height默认为0
     * @param front
     * @param rear
     * @param left
     * @param right
     */
    public Dimension(int front, int rear, int left, int right) {
        this.front = front;
        this.rear = rear;
        this.left = left;
        this.right = right;
        this.height = 0;
    }

    public int getRadius(){
        if(this.radius != 0){
            return radius;
        }else{
            int l = Math.max(this.front, this.rear);
            int w = Math.max(this.left, this.right);
            return (int)Math.sqrt(l * l + w * w);
        }
    }
}
