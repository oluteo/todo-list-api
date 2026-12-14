package com.todoapi.common;

import org.springframework.stereotype.Component;

// Ids are the current time in milliseconds, shifted left 12 bits. They keep increasing with
// creation time, and they stay below 2^53, the largest integer that JavaScript clients can read
// exactly.
@Component
public class IdGenerator {

    private long last;

    public synchronized long next() {
        last = Math.max(System.currentTimeMillis() << 12, last + 1);
        return last;
    }
}
