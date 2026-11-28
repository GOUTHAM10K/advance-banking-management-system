import java.security.SecureRandom;
import java.security.MessageDigest;
import java.util.Base64;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

public class PinUtil {

    // Generate secure PIN hash
    public static String hashPin(String pin)
            throws Exception {

        byte[] salt = new byte[16];
        new SecureRandom().nextBytes(salt);

        PBEKeySpec spec = new PBEKeySpec(
                pin.toCharArray(),
                salt,
                600000,
                256);

        try {
            byte[] hash = SecretKeyFactory
                    .getInstance("PBKDF2WithHmacSHA256")
                    .generateSecret(spec)
                    .getEncoded();

            return Base64.getEncoder()
                    .encodeToString(salt)
                    + ":" +
                    Base64.getEncoder()
                            .encodeToString(hash);

        } finally {
            spec.clearPassword();
        }
    }

    // Verify customer PIN
    public static boolean verifyPin(
            String pin, String storedHash)
            throws Exception {

        if (pin == null || !pin.matches("[0-9]{4}")) {
            return false;
        }

        String[] parts = storedHash.split(":");

        byte[] salt = Base64.getDecoder()
                .decode(parts[0]);

        byte[] originalHash = Base64.getDecoder()
                .decode(parts[1]);

        PBEKeySpec spec = new PBEKeySpec(
                pin.toCharArray(),
                salt,
                600000,
                256);

        try {
            byte[] enteredHash = SecretKeyFactory
                    .getInstance("PBKDF2WithHmacSHA256")
                    .generateSecret(spec)
                    .getEncoded();

            return MessageDigest.isEqual(
                    originalHash, enteredHash);

        } finally {
            spec.clearPassword();
        }
    }
}