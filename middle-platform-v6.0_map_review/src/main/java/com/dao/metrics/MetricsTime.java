package com.dao.metrics;



import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.CompoundIndexes;
import org.springframework.data.mongodb.core.mapping.Document;

@AllArgsConstructor
@NoArgsConstructor
@Data
@Document(collection = "DaoMetricsTime")
@CompoundIndexes(
        {
                @CompoundIndex(name = "timeIndex", def = "{time : 1 }"),
                @CompoundIndex(name = "timeIndex2", def = "{code : 1 }")
        })
public class MetricsTime {


    @Id
    private String id;

    private String code; //前端显示用

    private Integer siteId;

    //锁定时间
    private long clockTime;

    //已统计次数
    private Integer count;

    //最小时间
    double min;

    //最大时间
    double max;

    //当前耗时
    double mean;

    //其余统计
    Object others;

    private long time = System.currentTimeMillis();


    public MetricsTime(String code,long clockTime,Integer count,double min,double max,double mean,Object others){
        this.code = code;
        this.clockTime = clockTime;
        this.count = count;
        this.min = min;
        this.max = max;
        this.mean = mean;
        this.others = others;
    }
}
