package com.members.app;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.Base64;
import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/** Encrypts bank account numbers at rest. Production must keep the key stable and secret. */
@Service
public class BankDataCrypto {
  private static final Logger log = LoggerFactory.getLogger(BankDataCrypto.class);
  private static final String VERSION = "v1:";
  private static final int NONCE_SIZE = 12;
  private static final int TAG_BITS = 128;
  private final SecretKeySpec key;
  private final SecureRandom random = new SecureRandom();

  public BankDataCrypto(@Value("${app.bank.encryption-key}") String base64Key) {
    boolean fromEnv = System.getenv("BANK_DATA_ENCRYPTION_KEY") != null;
    try {
      byte[] raw = Base64.getDecoder().decode(base64Key);
      if (raw.length != 32) throw new IllegalArgumentException("decoded to " + raw.length + " bytes, expected exactly 32");
      key = new SecretKeySpec(raw, "AES");
      log.info("Bank encryption key loaded from {} (decoded {} bytes)", fromEnv ? "environment variable BANK_DATA_ENCRYPTION_KEY" : "default fallback", raw.length);
    } catch (IllegalArgumentException ex) {
      log.error("Bank encryption key failed to load from {}", fromEnv ? "environment variable BANK_DATA_ENCRYPTION_KEY" : "default fallback");
      throw new IllegalStateException(
          "Invalid BANK_DATA_ENCRYPTION_KEY: must be standard Base64 encoding of exactly 32 random bytes "
          + "(44 characters including '=' padding). Generate one with: openssl rand -base64 32 "
          + "and set it as the BANK_DATA_ENCRYPTION_KEY environment variable. Cause: " + ex.getMessage(), ex);
    }
  }

  public String encrypt(String clearText) {
    if (clearText == null) return null;
    try {
      byte[] nonce = new byte[NONCE_SIZE]; random.nextBytes(nonce);
      Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
      cipher.init(Cipher.ENCRYPT_MODE, key, new GCMParameterSpec(TAG_BITS, nonce));
      byte[] ciphertext = cipher.doFinal(clearText.getBytes(StandardCharsets.UTF_8));
      byte[] value = ByteBuffer.allocate(nonce.length + ciphertext.length).put(nonce).put(ciphertext).array();
      return VERSION + Base64.getEncoder().encodeToString(value);
    } catch (Exception ex) { throw new IllegalStateException("Could not encrypt bank account number", ex); }
  }

  public String decrypt(String value) {
    if (value == null || !value.startsWith(VERSION)) return value; // legacy dev/demo plaintext migration
    try {
      byte[] packed = Base64.getDecoder().decode(value.substring(VERSION.length()));
      if (packed.length <= NONCE_SIZE) throw new IllegalArgumentException("Invalid ciphertext");
      ByteBuffer buffer = ByteBuffer.wrap(packed);
      byte[] nonce = new byte[NONCE_SIZE]; buffer.get(nonce);
      byte[] ciphertext = new byte[buffer.remaining()]; buffer.get(ciphertext);
      Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
      cipher.init(Cipher.DECRYPT_MODE, key, new GCMParameterSpec(TAG_BITS, nonce));
      return new String(cipher.doFinal(ciphertext), StandardCharsets.UTF_8);
    } catch (Exception ex) { throw new IllegalStateException("Could not decrypt bank account number; check BANK_DATA_ENCRYPTION_KEY", ex); }
  }

  public boolean isEncrypted(String value) { return value != null && value.startsWith(VERSION); }

  public static String mask(String number) {
    if (number == null || number.isBlank()) return "";
    String clean = number.trim();
    return "•".repeat(Math.max(0, clean.length() - 4)) + clean.substring(Math.max(0, clean.length() - 4));
  }
}
