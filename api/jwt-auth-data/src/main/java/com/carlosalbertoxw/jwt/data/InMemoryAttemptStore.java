package com.carlosalbertoxw.jwt.data;

import com.carlosalbertoxw.jwt.core.store.AttemptStore;
import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import java.util.Queue;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;

/**
 * Intentos fallidos de login/refresh en memoria (para el rate limiting).
 *
 * <p>Toda modificacion de una clave pasa por {@code compute}, que es atomico por
 * clave: contar y registrar no se pueden intercalar entre peticiones simultaneas.
 */
public class InMemoryAttemptStore implements AttemptStore {

    private final Map<String, Queue<Instant>> attempts = new ConcurrentHashMap<>();

    @Override
    public boolean tryAdd(String key, Instant since, int max, Instant at) {
        boolean[] added = {false};
        attempts.compute(key, (k, queue) -> {
            Queue<Instant> q = queue == null ? new ConcurrentLinkedQueue<>() : queue;
            if (q.stream().filter(a -> !a.isBefore(since)).count() < max) {
                q.add(at);
                added[0] = true;
            }
            return q.isEmpty() ? null : q;
        });
        return added[0];
    }

    @Override
    public void removeOne(String key, Instant at) {
        attempts.computeIfPresent(key, (k, queue) -> {
            queue.remove(at);
            return queue.isEmpty() ? null : queue;
        });
    }

    @Override
    public Optional<Instant> oldestSince(String key, Instant since) {
        return stream(key).filter(at -> !at.isBefore(since)).min(Instant::compareTo);
    }

    @Override
    public void deleteKey(String key) {
        attempts.remove(key);
    }

    @Override
    public void purgeBefore(Instant before) {
        for (String key : attempts.keySet()) {
            attempts.computeIfPresent(key, (k, queue) -> {
                queue.removeIf(at -> at.isBefore(before));
                return queue.isEmpty() ? null : queue;
            });
        }
    }

    private java.util.stream.Stream<Instant> stream(String key) {
        Queue<Instant> queue = attempts.get(key);
        return queue == null ? java.util.stream.Stream.empty() : queue.stream();
    }
}
