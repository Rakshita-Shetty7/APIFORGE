package com.apiforge.ratelimit;

import org.junit.jupiter.api.Test;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

class RateLimiterServiceTest {

    @Test
    void enforcesLimitAndHandlesConcurrentRequestsSafely() throws InterruptedException {
        RateLimiterService limiter = new RateLimiterService();
        int limit = 10;
        int threads = 20;
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CountDownLatch latch = new CountDownLatch(threads);
        AtomicInteger allowed = new AtomicInteger();
        AtomicInteger blocked = new AtomicInteger();

        for (int i = 0; i < threads; i++) {
            pool.submit(() -> {
                try {
                    var res = limiter.checkAndIncrement(999L, limit);
                    if (res.allowed()) allowed.incrementAndGet();
                    else blocked.incrementAndGet();
                } finally {
                    latch.countDown();
                }
            });
        }
        latch.await();
        pool.shutdown();

        assertThat(allowed.get()).isEqualTo(10);
        assertThat(blocked.get()).isEqualTo(10);
    }
}
