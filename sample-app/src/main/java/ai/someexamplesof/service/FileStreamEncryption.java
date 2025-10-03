package ai.someexamplesof.service;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.security.SecureRandom;
import java.util.Base64;

import javax.crypto.Cipher;
import javax.crypto.CipherInputStream;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;

public class FileStreamEncryption {

    private static final String AES = "AES";
    private static final String AES_GCM_NO_PADDING = "AES/GCM/NoPadding";
    private static final int GCM_TAG_LENGTH = 128;
    private static final int AES_KEY_SIZE = 256;
    private static final int IV_SIZE = 12;

    // Generate a 256-bit AES key
    public static SecretKey generateAESKey() throws Exception {
        KeyGenerator keyGenerator = KeyGenerator.getInstance(AES);
        keyGenerator.init(AES_KEY_SIZE, SecureRandom.getInstanceStrong());
        return keyGenerator.generateKey();
    }

    // encrypt an input stream
    public static InputStream encryptFileInputStream(InputStream inputStream, SecretKey key) throws Exception {
        // Read all bytes from the provided InputStream
        byte[] fileBytes = inputStream.readAllBytes();
        inputStream.close();

        Cipher cipher = Cipher.getInstance(AES_GCM_NO_PADDING);
        byte[] iv = new byte[IV_SIZE];
        SecureRandom random = SecureRandom.getInstanceStrong();
        random.nextBytes(iv);
        GCMParameterSpec spec = new GCMParameterSpec(GCM_TAG_LENGTH, iv);
        cipher.init(Cipher.ENCRYPT_MODE, key, spec);

        byte[] encryptedBytes = cipher.doFinal(fileBytes);

        // Concatenate IV + encrypted bytes for storage/transmission
        ByteBuffer byteBuffer = ByteBuffer.allocate(iv.length + encryptedBytes.length);
        byteBuffer.put(iv);
        byteBuffer.put(encryptedBytes);
        byte[] cipherMessage = byteBuffer.array();

        // Encode to Base64 to represent as string
        byte[] base64Bytes = Base64.getEncoder().encode(cipherMessage);
        return new ByteArrayInputStream(base64Bytes);
    }

    // decrypt base64 string for the file
    public static InputStream decryptBase64Stream(InputStream base64CipherStream, SecretKey key) throws Exception {
        // Wrap the input stream with a Base64 decoder
        InputStream decodedStream = Base64.getDecoder().wrap(base64CipherStream);

        // Read IV first (not encrypted, typically prepended to the cipher text)
        byte[] iv = decodedStream.readNBytes(IV_SIZE);

        if (iv.length < IV_SIZE) {
            throw new IllegalArgumentException("Invalid encrypted data, missing IV.");
        }

        // Initialize cipher for decryption
        Cipher cipher = Cipher.getInstance(AES_GCM_NO_PADDING);
        GCMParameterSpec spec = new GCMParameterSpec(GCM_TAG_LENGTH, iv);
        cipher.init(Cipher.DECRYPT_MODE, key, spec);

        // Create CipherInputStream to decrypt on-the-fly
        return new CipherInputStream(decodedStream, cipher);
    }

    // Serialize SecretKey to Base64 String
    public static String secretKeyToString(SecretKey secretKey) {
        byte[] encoded = secretKey.getEncoded();
        return Base64.getEncoder().encodeToString(encoded);
    }

    // Deserialize Base64 String back to SecretKey
    public static SecretKey stringToSecretKey(String keyString) {
        byte[] decodedKey = Base64.getDecoder().decode(keyString);
        return new SecretKeySpec(decodedKey, 0, decodedKey.length, AES);
    }

}