package com.apiforge.ratelimit;

import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Thread-safe per-API-key fixed-window rate limiter (1-minute windows).
 * Note: Suitable for single-instance deployments; distributed deployments
 * should replace this with Redis-backed atomic counters.
 */
@Service
public class RateLimiterService {
    private static final long WINDOW_SECONDS = 60L;

    public record RateLimitResult(boolean allowed, int limit, int remaining, long retryAfterSeconds) {}

    private static final class WindowCounter {
        volatile long windowEpochMinute;
        final AtomicInteger count = new AtomicInteger(0);

        WindowCounter(long windowEpochMinute) {
            this.windowEpochMinute = windowEpochMinute;
        }
    }

    private final ConcurrentHashMap<Long, WindowCounter> counters = new ConcurrentHashMap<>();

    public RateLimitResult checkAndIncrement(Long apiKeyId, int limitPerMinute) {
        long nowSeconds = Instant.now().getEpochSecond();
        long currentWindow = nowSeconds / WINDOW_SECONDS;
        long secondsIntoWindow = nowSeconds % WINDOW_SECONDS;
        long retryAfter = Math.max(1L, WINDOW_SECONDS - secondsIntoWindow);

        WindowCounter counter = counters.computeIfAbsent(apiKeyId, id -> new WindowCounter(currentWindow));
        synchronized (counter) {
            if (counter.windowEpochMinute != currentWindow) {
                counter.windowEpochMinute = currentWindow;
                counter.count.set(0);
            }
            int current = counter.count.incrementAndGet();
            if (current > limitPerMinute) {
                return new RateLimitResult(false, limitPerMinute, 0, retryAfter);
            }
            return new RateLimitResult(true, limitPerMinute, Math.max(0, limitPerMinute - current), 0);
        }
    }

    public int getCurrentWindowUsage(Long apiKeyId) {
        WindowCounter counter = counters.get(apiKeyId);
        if (counter == null) return 0;
        long currentWindow = Instant.now().getEpochSecond() / WINDOW_SECONDS;
        return counter.windowEpochMinute == currentWindow ? counter.count.get() : 0;
    }

    public void resetAll() {
        counters.clear();
    }
}
