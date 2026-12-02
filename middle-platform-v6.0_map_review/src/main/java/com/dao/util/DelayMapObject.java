package com.dao.util;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class DelayMapObject {
    private Object value;
    private long ttl;
}
