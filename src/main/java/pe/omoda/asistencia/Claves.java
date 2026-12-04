package pe.omoda.asistencia;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

final class Claves {
    private static final String PREFIJO = "pbkdf2-sha256$";
    private static final int ITERACIONES = 600_000;
    private static final SecureRandom AZAR = new SecureRandom();

    private Claves() {
    }

    static String proteger(char[] clave) {
        byte[] sal = new byte[16];
        AZAR.nextBytes(sal);
        Base64.Encoder base64 = Base64.getEncoder();
        return PREFIJO + ITERACIONES + "$" + base64.encodeToString(sal)
                + "$" + base64.encodeToString(derivar(clave, sal, ITERACIONES));
    }

    static boolean heredada(String almacenada) {
        return !almacenada.startsWith(PREFIJO);
    }

    static boolean coincide(char[] clave, String almacenada) {
        if (heredada(almacenada)) {
            return MessageDigest.isEqual(new String(clave).getBytes(StandardCharsets.UTF_8),
                    almacenada.getBytes(StandardCharsets.UTF_8));
        }
        try {
            String[] partes = almacenada.split("\\$", -1);
            if (partes.length != 4) {
                return false;
            }
            int iteraciones = Integer.parseInt(partes[1]);
            byte[] sal = Base64.getDecoder().decode(partes[2]);
            byte[] hash = Base64.getDecoder().decode(partes[3]);
            return iteraciones >= ITERACIONES && iteraciones <= 2_000_000
                    && sal.length >= 16 && hash.length == 32
                    && MessageDigest.isEqual(hash, derivar(clave, sal, iteraciones));
        } catch (IllegalArgumentException ex) {
            return false;
        }
    }

    private static byte[] derivar(char[] clave, byte[] sal, int iteraciones) {
        PBEKeySpec especificacion = new PBEKeySpec(clave, sal, iteraciones, 256);
        try {
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                    .generateSecret(especificacion).getEncoded();
        } catch (GeneralSecurityException ex) {
            throw new IllegalStateException("Java no admite PBKDF2 con HMAC-SHA-256.", ex);
        } finally {
            especificacion.clearPassword();
        }
    }
}
