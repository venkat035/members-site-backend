package com.members.app;

import com.members.app.Models.PasswordResetToken;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.List;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PasswordResetService {
  private static final SecureRandom RANDOM = new SecureRandom();
  private final Repos.Users users;
  private final Repos.PasswordResetTokens tokens;
  private final PasswordEncoder passwordEncoder;
  private final ObjectProvider<JavaMailSender> mailSenders;
  private final String mailHost;
  private final String mailFrom;
  private final String resetBaseUrl;
  private final long tokenMinutes;

  public PasswordResetService(Repos.Users users, Repos.PasswordResetTokens tokens,
                              PasswordEncoder passwordEncoder, ObjectProvider<JavaMailSender> mailSenders,
                              @Value("${spring.mail.host:}") String mailHost,
                              @Value("${app.mail.from:}") String mailFrom,
                              @Value("${app.mail.reset-base-url}") String resetBaseUrl,
                              @Value("${app.mail.reset-token-minutes:20}") long tokenMinutes) {
    this.users = users; this.tokens = tokens; this.passwordEncoder = passwordEncoder;
    this.mailSenders = mailSenders; this.mailHost = mailHost; this.mailFrom = mailFrom;
    this.resetBaseUrl = resetBaseUrl; this.tokenMinutes = Math.max(5, Math.min(tokenMinutes, 60));
  }

  @Transactional
  public void requestReset(String email) {
    if (email == null || email.isBlank() || mailHost.isBlank() || mailFrom.isBlank()) return;
    List<Models.AppUser> matches = users.findByEmailIgnoreCase(email.trim());
    if (matches.size() != 1 || !matches.get(0).active) return;
    JavaMailSender sender = mailSenders.getIfAvailable();
    if (sender == null) return;

    Models.AppUser member = matches.get(0);
    tokens.deleteByUserId(member.userId);
    byte[] random = new byte[32]; RANDOM.nextBytes(random);
    String rawToken = Base64.getUrlEncoder().withoutPadding().encodeToString(random);
    PasswordResetToken token = new PasswordResetToken();
    token.userId = member.userId;
    token.tokenHash = sha256(rawToken);
    token.expiresAt = Instant.now().plus(tokenMinutes, ChronoUnit.MINUTES);
    tokens.save(token);

    try {
      var message = new SimpleMailMessage();
      message.setFrom(mailFrom);
      message.setTo(member.email);
      message.setSubject("Krest Victory password reset");
        message.setText("Use this one-time link to reset your password: " + resetBaseUrl
          + "#token=" + rawToken + "\nThe link expires in " + tokenMinutes + " minutes.");
      sender.send(message);
    } catch (RuntimeException ex) {
      tokens.deleteByUserId(member.userId);
      throw ex;
    }
  }

  @Transactional
  public void resetPassword(String rawToken, String newPassword) {
    if (rawToken == null || rawToken.isBlank() || rawToken.length() > 128)
      throw new IllegalArgumentException("Reset link is invalid or expired");
    Instant now = Instant.now();
    PasswordResetToken token = tokens.findByTokenHashAndUsedAtIsNullAndExpiresAtAfter(sha256(rawToken), now)
        .orElseThrow(() -> new IllegalArgumentException("Reset link is invalid or expired"));
    Models.AppUser member = users.findByUserId(token.userId)
        .filter(user -> user.active)
        .orElseThrow(() -> new IllegalArgumentException("Reset link is invalid or expired"));
    member.passwordHash = passwordEncoder.encode(newPassword);
    users.save(member);
    token.usedAt = now;
    tokens.save(token);
    tokens.deleteByUserId(member.userId);
  }

  @Transactional
  public void invalidateForUser(String userId) {
    tokens.deleteByUserId(userId);
  }

  private static String sha256(String value) {
    try {
      byte[] digest = MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8));
      return java.util.HexFormat.of().formatHex(digest);
    } catch (java.security.NoSuchAlgorithmException ex) {
      throw new IllegalStateException("SHA-256 is unavailable", ex);
    }
  }
}
