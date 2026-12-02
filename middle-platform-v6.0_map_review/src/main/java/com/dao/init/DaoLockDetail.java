package com.dao.init;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "DaoLockDetail")
public class DaoLockDetail {

    @Id
    private String key;

    private String ip;

    private int port;

    private long time;

    private boolean flag;
}
