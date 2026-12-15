package com.carlosalbertoxw.jwt.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.carlosalbertoxw.jwt.core.ratelimit.RateLimiter;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.Test;

class RateLimiterTest {

    private final AuthServiceTest.MutableClock clock =
            new AuthServiceTest.MutableClock(Instant.parse("2026-01-01T00:00:00Z"));
    private final RateLimiter limiter = new RateLimiter(new InMemoryAttemptStore(), 3, Duration.ofMinutes(1), clock);

    @Test
    void reservesUpToTheLimitThenBlocksAndReportsRetryAfter() {
        for (int i = 0; i < 3; i++) {
            assertTrue(limiter.tryAcquire("login:user:admin").isPresent());
        }

        assertTrue(limiter.tryAcquire("login:user:admin").isEmpty());
        long retryAfter = limiter.retryAfterSeconds("login:user:admin");
        assertTrue(retryAfter > 0 && retryAfter <= 60, "Retry-After fuera de rango: " + retryAfter);
    }

    @Test
    void releasedAttemptsDoNotCountAsFailures() {
        for (int i = 0; i < 5; i++) {
            Optional<Instant> attempt = limiter.tryAcquire("login:ip:10.0.0.1");
            assertTrue(attempt.isPresent());
            limiter.release("login:ip:10.0.0.1", attempt.get());
        }

        assertTrue(limiter.tryAcquire("login:ip:10.0.0.1").isPresent());
    }

    @Test
    void keysAreIndependentAndClearResets() {
        for (int i = 0; i < 3; i++) {
            limiter.tryAcquire("login:user:admin");
        }

        assertTrue(limiter.tryAcquire("login:user:user").isPresent());
        limiter.clear("login:user:admin");
        assertTrue(limiter.tryAcquire("login:user:admin").isPresent());
    }

    @Test
    void failuresOutsideTheWindowDoNotCount() {
        for (int i = 0; i < 3; i++) {
            limiter.tryAcquire("login:ip:10.0.0.1");
        }

        clock.advance(Duration.ofSeconds(61));

        assertTrue(limiter.tryAcquire("login:ip:10.0.0.1").isPresent());
    }

    @Test
    void concurrentAttemptsCannotExceedTheLimit() throws Exception {
        int threads = 16;
        CountDownLatch start = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        Callable<Boolean> attempt = () -> {
            start.await();
            return limiter.tryAcquire("login:user:rafaga").isPresent();
        };
        List<Future<Boolean>> results = new ArrayList<>();
        for (int i = 0; i < threads; i++) {
            results.add(pool.submit(attempt));
        }
        start.countDown();

        long acquired = 0;
        for (Future<Boolean> result : results) {
            if (result.get()) {
                acquired++;
            }
        }
        pool.shutdown();

        assertEquals(3, acquired, "Una rafaga simultanea no puede superar el limite");
    }
}
