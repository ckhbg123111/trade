package main.java.app.util;

import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;

public class RateLimiter {
    private final long permitsPerSecond;
    private final AtomicLong nextFreeTimeNs = new AtomicLong(0);
    private final long intervalNs;

    public RateLimiter(long permitsPerSecond) {
        if (permitsPerSecond <= 0) throw new IllegalArgumentException("permitsPerSecond>0");
        this.permitsPerSecond = permitsPerSecond;
        this.intervalNs = TimeUnit.SECONDS.toNanos(1) / permitsPerSecond;
    }

    public void acquire() {
        while (true) {
            long now = System.nanoTime();
            long free = nextFreeTimeNs.get();
            if (now >= free) {
                if (nextFreeTimeNs.compareAndSet(free, now + intervalNs)) {
                    return;
                }
            } else {
                long sleepNs = free - now;
                try {
                    TimeUnit.NANOSECONDS.sleep(sleepNs);
                } catch (InterruptedException ignored) {
                    Thread.currentThread().interrupt();
                    return;
                }
            }
        }
    }
}


