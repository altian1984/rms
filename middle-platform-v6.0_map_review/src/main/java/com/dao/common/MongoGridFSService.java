package com.dao.common;

import com.dao.common.log.RMSLogService;
import com.dao.util.Util;
import com.mongodb.client.gridfs.GridFSBucket;
import com.mongodb.client.gridfs.GridFSBuckets;
import com.mongodb.client.model.Filters;
import lombok.extern.slf4j.Slf4j;
import org.bson.BsonString;
import org.bson.BsonValue;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.UnsupportedEncodingException;

@Slf4j
@Service
public class MongoGridFSService {

    private RMSLogService rmsLogService;

    @Autowired
    void initLog(RMSLogService rmsLogService) {
        rmsLogService.setLog(log);
        this.rmsLogService = rmsLogService;
    }

    @Autowired
    private MongoTemplate mongoTemplate;

    public void saveBigFile(Object o,String id,String fileName){
        if(o == null){
            return;
        }
        Class clazz = o.getClass();
        String bucketName = getDBFileName(clazz);
        if(StringUtils.isEmpty(fileName)){
            fileName = bucketName;
        }
        BsonValue bsonValue = new BsonString(id);

        GridFSBucket gridFSBucket = GridFSBuckets.create(mongoTemplate.getDb(), bucketName);

        //先查询是否有数据，有就先删除
        if(gridFSBucket.find(Filters.eq("_id",bsonValue)).first() != null){
            gridFSBucket.delete(bsonValue);
        }

        InputStream inputStream = new ByteArrayInputStream(Util.GSON.toJson(o).getBytes());

        gridFSBucket.uploadFromStream(bsonValue,fileName, inputStream);

    }

    public Object getBigFile(String id,Class clazz){
        String bucketName = getDBFileName(clazz);
        GridFSBucket gridFSBucket = GridFSBuckets.create(mongoTemplate.getDb(), bucketName);
        BsonValue bsonValue = new BsonString(id);
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        gridFSBucket.downloadToStream(bsonValue, baos);
        String result = null;
        try {
            result = baos.toString("UTF-8");
        } catch (UnsupportedEncodingException e) {
            e.printStackTrace();
        }
        return Util.GSON.fromJson(result,clazz);
    }

    public void deleteBigFile(String id,Class clazz){
        String bucketName = getDBFileName(clazz);
        GridFSBucket gridFSBucket = GridFSBuckets.create(mongoTemplate.getDb(), bucketName);
        BsonValue bsonValue = new BsonString(id);
        //先查询是否有数据，有就先删除
        if(gridFSBucket.find(Filters.eq("_id",bsonValue)).first() != null){
            gridFSBucket.delete(bsonValue);
        }
    }

    public String getDBFileName(Class clazz){
        String bucketName = clazz.getSimpleName();
        Document document = null;
        if(clazz.getAnnotation(Document.class) != null){
            document = (Document)clazz.getAnnotation(Document.class);
        }
        if(document != null){
            bucketName = document.collection();
        }
        return bucketName;
    }
}
