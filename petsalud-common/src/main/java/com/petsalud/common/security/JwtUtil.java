package com.petsalud.common.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;

import javax.crypto.SecretKey;
import java.util.Date;

/** Genera y valida los JWT que comparten los microservicios. */
public class JwtUtil {

    public static final String CLAIM_ID = "uid";
    public static final String CLAIM_ROL = "rol";
    public static final String ROL_SERVICIO = "SERVICIO";
    private static final long EXPIRACION_SERVICIO_MS = 5 * 60 * 1000;

    private final SecretKey clave;
    private final long expiracionMs;
    private final String emisor;

    public JwtUtil(String secretoBase64, long expiracionMs, String emisor) {
        // hmacShaKeyFor rechaza claves de menos de 256 bits
        this.clave = Keys.hmacShaKeyFor(Decoders.BASE64.decode(secretoBase64));
        this.expiracionMs = expiracionMs;
        this.emisor = emisor;
    }

    /** Token de un usuario: correo como sujeto, id y rol como claims. */
    public String generarToken(Long id, String email, String rol) {
        return construir(email, id, rol, expiracionMs);
    }

    /** Token de corta duracion para llamadas entre microservicios. */
    public String generarTokenServicio(String nombreServicio) {
        return construir(nombreServicio, 0L, ROL_SERVICIO, EXPIRACION_SERVICIO_MS);
    }

    private String construir(String sujeto, Long id, String rol, long duracionMs) {
        Date ahora = new Date();
        return Jwts.builder()
                .subject(sujeto)
                .issuer(emisor)
                .claim(CLAIM_ID, id)
                .claim(CLAIM_ROL, rol)
                .issuedAt(ahora)
                .expiration(new Date(ahora.getTime() + duracionMs))
                .signWith(clave, Jwts.SIG.HS256)
                .compact();
    }

    /** Verifica firma, emisor y expiracion. Lanza JwtException si el token no es valido. */
    public UsuarioAutenticado validarToken(String token) {
        Claims claims = Jwts.parser()
                .verifyWith(clave)
                .requireIssuer(emisor)
                .build()
                .parseSignedClaims(token)
                .getPayload();
        Number id = claims.get(CLAIM_ID, Number.class);
        return new UsuarioAutenticado(id == null ? null : id.longValue(), claims.getSubject(),
                claims.get(CLAIM_ROL, String.class));
    }

    public long getExpiracionSegundos() {
        return expiracionMs / 1000;
    }
}
