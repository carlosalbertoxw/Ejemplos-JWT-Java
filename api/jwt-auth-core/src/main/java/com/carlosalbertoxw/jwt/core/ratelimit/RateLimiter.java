package com.carlosalbertoxw.jwt.core.ratelimit;

import com.carlosalbertoxw.jwt.core.store.AttemptStore;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

/**
 * Limite de intentos con ventana deslizante (proteccion anti fuerza bruta).
 *
 * <p>Solo cuentan los intentos FALLIDOS: tras {@code maxAttempts} fallos dentro de
 * la ventana, la clave queda bloqueada hasta que el mas antiguo salga de ella. La
 * clave agrupa los intentos, p. ej. {@code login:user:<usuario>} o
 * {@code login:ip:<ip>}.
 *
 * <p>Cada intento se reserva ANTES de verificar la contrasena ({@link #tryAcquire}) y
 * se devuelve si sale bien ({@link #release}). Asi, peticiones simultaneas no pueden
 * saltarse el limite: cada una ocupa su lugar en el contador mientras se verifica,
 * en vez de mirar un contador que todavia no se actualizo.
 */
public class RateLimiter {

    private final AttemptStore attempts;
    private final int maxAttempts;
    private final Duration window;
    private final Clock clock;

    public RateLimiter(AttemptStore attempts, int maxAttempts, Duration window, Clock clock) {
        this.attempts = attempts;
        this.maxAttempts = maxAttempts;
        this.window = window;
        this.clock = clock;
    }

    /**
     * Reserva un intento: devuelve el instante registrado (para {@link #release}),
     * o vacio si la clave ya agoto sus intentos y hay que responder 429.
     */
    public Optional<Instant> tryAcquire(String key) {
        Instant now = clock.instant();
        // Mantenimiento oportunista: descartar intentos fuera de la ventana.
        attempts.purgeBefore(now.minus(window));
        return attempts.tryAdd(key, now.minus(window), maxAttempts, now) ? Optional.of(now) : Optional.empty();
    }

    /** Devuelve un intento reservado que termino bien: no cuenta como fallo. */
    public void release(String key, Instant attempt) {
        attempts.removeOne(key, attempt);
    }

    /** Segundos que faltan para poder reintentar (para el header Retry-After). */
    public long retryAfterSeconds(String key) {
        return attempts.oldestSince(key, windowStart())
                .map(oldest -> Math.max(
                        0,
                        Duration.between(clock.instant(), oldest.plus(window)).toSeconds()))
                .orElse(0L);
    }

    public void clear(String key) {
        attempts.deleteKey(key);
    }

    private Instant windowStart() {
        return clock.instant().minus(window);
    }
}
