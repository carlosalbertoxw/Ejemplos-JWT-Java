package com.carlosalbertoxw.jwt.core.model;

import java.time.Instant;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Refresh token persistido en el servidor y revocable. El store lo indexa por el
 * hash del valor: un volcado del almacen no permite suplantar sesiones.
 * Se rota en cada uso: al refrescar, el anterior queda inactivo.
 */
public class RefreshToken {

    private final long userId;
    private final Instant expiresAt;
    // null mientras el token esta activo; al revocarlo guarda el motivo.
    private final AtomicReference<RevocationReason> revocation = new AtomicReference<>();

    public RefreshToken(long userId, Instant expiresAt) {
        this.userId = userId;
        this.expiresAt = expiresAt;
    }

    public long getUserId() {
        return userId;
    }

    public boolean isActive() {
        return revocation.get() == null;
    }

    /** Motivo de la revocacion, o null si el token sigue activo. */
    public RevocationReason getRevocationReason() {
        return revocation.get();
    }

    public boolean isExpired(Instant now) {
        return !now.isBefore(expiresAt);
    }

    /**
     * Canjea el token: lo desactiva SOLO si seguia activo y vigente, y devuelve
     * si fue esta llamada la que lo hizo. El compareAndSet es atomico: si dos
     * peticiones llegan a la vez con el mismo token, solo una obtiene true.
     * Con un "if (isActive()) revoke()" en dos pasos, ambas pasarian la
     * comprobacion y recibirian un par valido cada una.
     */
    public boolean consume(Instant now) {
        return !isExpired(now) && revocation.compareAndSet(null, RevocationReason.ROTATED);
    }

    /**
     * Revoca el token si seguia activo. Si ya estaba revocado conserva el motivo
     * original: un token rotado (quiza robado) no se "limpia" pasandolo por el logout.
     */
    public void revoke(RevocationReason reason) {
        revocation.compareAndSet(null, reason);
    }
}
