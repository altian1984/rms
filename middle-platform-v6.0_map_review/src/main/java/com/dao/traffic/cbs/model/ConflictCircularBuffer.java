package com.dao.traffic.cbs.model;

import java.util.ArrayList;
import java.util.List;

/**
 * @author Mireille
 * @date 2025 08
 */
public class ConflictCircularBuffer {

    private final ConflictRelation[] buffer;
    private int index = 0;
    private int size = 0;

    public ConflictCircularBuffer(int capacity) {
        this.buffer = new ConflictRelation[capacity];
    }

    public void add(ConflictRelation data) {
        buffer[index] = data;
        index = (index + 1) % buffer.length;
        if (size < buffer.length) {
            size++;
        }
    }

    public List<ConflictRelation> getAll() {
        List<ConflictRelation> result = new ArrayList<>(size);
        for (int i = 0; i < size; i++) {
            int actualIndex = (index - size + i + buffer.length) % buffer.length;
            result.add(buffer[actualIndex]);
        }
        return result;
    }

}
