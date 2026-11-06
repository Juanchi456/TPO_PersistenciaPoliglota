package com.uade.tpo.seguridad;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

/** Hash SHA-256 en hexadecimal, el mismo que se guarda en usuario.contrasena_encriptada. */
public final class ContrasenaHasher {
    private ContrasenaHasher() {
    }

    public static String hash(String value) {
        if (value == null || value.isBlank()) throw new IllegalArgumentException("La contraseña es obligatoria");
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8));
            StringBuilder result = new StringBuilder();
            for (byte item : digest) result.append(String.format("%02x", item));
            return result.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 no está disponible", e);
        }
    }

    public static boolean coincide(String contrasena, String hashGuardado) {
        return hashGuardado != null && contrasena != null && !contrasena.isBlank()
                && MessageDigest.isEqual(hash(contrasena).getBytes(StandardCharsets.US_ASCII),
                hashGuardado.getBytes(StandardCharsets.US_ASCII));
    }
}
