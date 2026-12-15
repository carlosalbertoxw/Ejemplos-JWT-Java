package com.carlosalbertoxw.jwt.api.web;

import com.carlosalbertoxw.jwt.core.ratelimit.RateLimiter;
import java.time.Instant;

/**
 * Limites de intentos de los endpoints de autenticacion.
 *
 * @param account limite estricto por cuenta
 * @param ip      limite mas holgado por IP, compartido por todas las cuentas
 */
public record AuthRateLimits(RateLimiter account, RateLimiter ip) {

    /** Reserva un intento, o lanza TooManyAttemptsException si la clave ya agoto los suyos. */
    static Instant acquire(RateLimiter limiter, String key) {
        return limiter.tryAcquire(key).orElseThrow(() -> new TooManyAttemptsException(limiter.retryAfterSeconds(key)));
    }
}
