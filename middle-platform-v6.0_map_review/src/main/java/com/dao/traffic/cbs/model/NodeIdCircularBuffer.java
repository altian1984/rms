package com.dao.traffic.cbs.model;

import java.util.ArrayList;
import java.util.List;

class NodeIdCircularBuffer {

    private final boolean[] buffer;
    private int index = 0;
    private int size = 0;

    public NodeIdCircularBuffer(int capacity) {
        this.buffer = new boolean[capacity];
    }

    public void add(boolean data) {
        buffer[index] = data;
        index = (index + 1) % buffer.length;
        if (size < buffer.length) {
            size++;
        }
    }

    public List<Boolean> getAll() {
        List<Boolean> result = new ArrayList<>();
        for (int i = 0; i < size; i++) {
            result.add(buffer[(index + i) % buffer.length]);
        }
        return result;
    }

    public int queryUsedCount() {
        int count = 0;
        for (boolean b : buffer) {
            if (b) {
                count++;
            }
        }
        return count;
    }

    public int size() {
        return size;
    }

    public boolean isEmpty() {
        return size == 0;
    }

    public boolean isFull() {
        return size == buffer.length;
    }

    public boolean isAllFalse() {
        for (boolean b : buffer) {
            if (b) {
                return false;
            }
        }
        return true;
    }

}

