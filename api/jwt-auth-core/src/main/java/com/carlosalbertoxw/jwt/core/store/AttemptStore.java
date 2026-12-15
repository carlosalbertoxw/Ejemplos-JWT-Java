package com.carlosalbertoxw.jwt.core.store;

import java.time.Instant;
import java.util.Optional;

/** Registro de intentos fallidos para el rate limiting (clave + instante de cada fallo). */
public interface AttemptStore {

    /**
     * Registra el intento solo si la clave tiene menos de {@code max} desde {@code since}.
     * Debe ser atomico: contar y registrar en una sola operacion, para que dos
     * peticiones simultaneas no vean el mismo conteo y pasen las dos.
     *
     * @return true si el intento quedo registrado
     */
    boolean tryAdd(String key, Instant since, int max, Instant at);

    /** Quita un intento registrado (uno reservado que termino bien). */
    void removeOne(String key, Instant at);

    Optional<Instant> oldestSince(String key, Instant since);

    void deleteKey(String key);

    void purgeBefore(Instant before);
}
