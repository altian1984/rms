package com.dao.traffic.cbs.model;

import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * @author Jie.Tan
 * @date 2025/4/25 17:28
 */
@Data
@NoArgsConstructor
public class BlockRelation {
    public String source; //
    public String target;
    public int score;

    public BlockRelation(String source, String target) {
        this.source = source;
        this.target = target;
    }

    public BlockRelation(String source, String target, int score) {
        this.source = source;
        this.target = target;
        this.score = score;
    }




}
