package com.dao.common;

import java.util.LinkedList;
import java.util.concurrent.locks.ReentrantLock;

public class BoundedQueue<E> {

    private final LinkedList<E> queue = new LinkedList<>();
    private final ReentrantLock lock = new ReentrantLock();
    private final int maxSize;

    public BoundedQueue(int maxSize) {
        this.maxSize = maxSize;
    }

    public void offer(E element) {
        lock.lock();
        try {
            if (queue.size() >= maxSize) {
                queue.poll(); // 移除最老的元素
            }
            //TODO if(拿第一个元素看下，是否和现在分钟相同，相同就追加到现在这个，
            //不相同就新增一个，offer进去)
            queue.offer(element);
        } finally {
            lock.unlock();
        }
    }

    public E poll() {
        lock.lock();
        try {
            return queue.poll();
        } finally {
            lock.unlock();
        }
    }
}
