package com.dao.traffic.cbs.model;

import java.util.ArrayList;
import java.util.List;

class CircularBuffer {
    private final LocationData[] buffer;
    private int index = 0;
    private int size = 0;

    public CircularBuffer(int capacity) {
        this.buffer = new LocationData[capacity];
    }

    public void add(LocationData data) {
        buffer[index] = data;
        index = (index + 1) % buffer.length;
        if (size < buffer.length) {
            size++;
        }
    }

    public List<LocationData> getAll() {
        List<LocationData> result = new ArrayList<>(size);
        for (int i = 0; i < size; i++) {
            int actualIndex = (index - size + i + buffer.length) % buffer.length;
            result.add(buffer[actualIndex]);
        }
        return result;
    }
}

