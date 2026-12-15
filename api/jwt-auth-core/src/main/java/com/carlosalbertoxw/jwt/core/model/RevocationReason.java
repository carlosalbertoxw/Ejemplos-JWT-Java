package com.carlosalbertoxw.jwt.core.model;

/**
 * Por que se revoco un refresh token. Solo el reuso de un token que NO se cerro
 * con logout indica un posible robo.
 */
public enum RevocationReason {
    /** Se canjeo por un par nuevo (rotacion). */
    ROTATED,
    /** Su dueno cerro la sesion. */
    LOGOUT,
    /** Se revoco toda la familia del usuario tras detectar un reuso. */
    REUSE_DETECTED
}
