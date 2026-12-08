package com.members.app;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
  private static final String USER_ID = "userId";
  private static final String DISPLAY_NAME = "displayName";
  private static final String UNKNOWN_USER = "Unknown user";

  record SignupReq(
      @NotBlank @Pattern(regexp = "^\\w{4,30}$", message = "4-30 letters, numbers or underscore") String userId,
      @Email @Size(max = 120) String email,
      @NotBlank @Size(min = 8, max = 100) String password,
      @Size(max = 60) String displayName) {}
  record LoginReq(@NotBlank @Pattern(regexp = "^\\w{4,30}$") String userId,
                  @NotBlank @Size(max = 100) String password) {}
  record ChangeReq(String oldPassword, @NotBlank @Size(min = 8, max = 100) String newPassword) {}
  record ProfileReq(@Size(max = 60) String displayName, @Email @Size(max = 120) String email) {}

  private final Repos.Users users;
  private final PasswordEncoder enc;
  private final JwtService jwt;
  private final PasswordResetService passwordResets;
  private final Map<String, Deque<Long>> attempts = new ConcurrentHashMap<>();

  public AuthController(Repos.Users users, PasswordEncoder enc, JwtService jwt, PasswordResetService passwordResets) {
    this.users = users; this.enc = enc; this.jwt = jwt; this.passwordResets = passwordResets;
  }

  /** Simple in-memory limiter: 10 attempts per 15 minutes per IP + user ID (per server instance). */
  private boolean limited(String key) {
    long now = System.currentTimeMillis();
    Deque<Long> d = attempts.computeIfAbsent(key, k -> new ArrayDeque<>());
    synchronized (d) {
      while (!d.isEmpty() && now - d.peekFirst() > 900_000) d.pollFirst();
      if (d.size() >= 10) return true;
      d.addLast(now);
      return false;
    }
  }

  private Map<String, String> session(Models.AppUser u) {
    return Map.of("token", jwt.create(u.userId, u.role), USER_ID, u.userId, "role", u.role,
      DISPLAY_NAME, u.displayName == null || u.displayName.isBlank() ? u.userId : u.displayName,
        "email", u.email == null ? "" : u.email);
  }

  @PostMapping("/signup")
  public Map<String, String> signup(@Valid @RequestBody SignupReq r) {
    if (users.existsByUserId(r.userId()))
      throw new ResponseStatusException(HttpStatus.CONFLICT, "That user ID is taken");
    var u = new Models.AppUser();
    u.userId = r.userId(); u.email = normalizeEmail(r.email()); u.displayName = r.displayName();
    u.passwordHash = enc.encode(r.password());
    u.role = "USER"; // admins are never created through sign-up
    return session(users.save(u));
  }

  @PostMapping("/login")
  public ResponseEntity<Map<String, String>> login(@Valid @RequestBody LoginReq r, HttpServletRequest req) {
    if (limited(req.getRemoteAddr() + ":" + r.userId()))
      return ResponseEntity.status(429).body(Map.of("error", "Too many attempts. Try again in 15 minutes."));
    var u = users.findByUserId(r.userId()).orElse(null);
    if (u == null || !u.active || !enc.matches(r.password(), u.passwordHash))
      return ResponseEntity.status(401).body(Map.of("error", "Invalid user ID or password"));
    return ResponseEntity.ok(session(u));
  }

  @GetMapping("/me")
  public Map<String, String> me(Authentication auth) {
    var u = users.findByUserId(auth.getName())
        .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, UNKNOWN_USER));
      return Map.of(USER_ID, u.userId, "role", u.role, DISPLAY_NAME, u.displayName == null ? u.userId : u.displayName);
  }

  @PostMapping("/change-password")
  public Map<String, String> change(@Valid @RequestBody ChangeReq r, Authentication auth) {
    var u = users.findByUserId(auth.getName())
        .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, UNKNOWN_USER));
    if (r.oldPassword() == null || !enc.matches(r.oldPassword(), u.passwordHash))
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Current password is incorrect");
    u.passwordHash = enc.encode(r.newPassword());
    users.save(u);
    passwordResets.invalidateForUser(u.userId);
    return Map.of("status", "ok");
  }

  @PutMapping("/profile")
  public Map<String, String> updateProfile(@Valid @RequestBody ProfileReq r, Authentication auth) {
    var u = users.findByUserId(auth.getName())
        .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, UNKNOWN_USER));
    u.displayName = r.displayName() == null ? "" : r.displayName().trim();
    u.email = normalizeEmail(r.email());
    users.save(u);
    return Map.of(USER_ID, u.userId, DISPLAY_NAME, u.displayName.isBlank() ? u.userId : u.displayName,
      "email", u.email == null ? "" : u.email);
  }

  private static String normalizeEmail(String email) {
    if (email == null || email.isBlank()) return null;
    return email.trim().toLowerCase(Locale.ROOT);
  }
}
