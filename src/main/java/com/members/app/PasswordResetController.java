package com.members.app;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/auth")
public class PasswordResetController {
  private static final Map<String, String> GENERIC_RESPONSE =
      Map.of("message", "If an active account matches that email, reset instructions will be sent.");
  private final PasswordResetService resetService;
  private final Map<String, Deque<Long>> attempts = new ConcurrentHashMap<>();

  record ForgotRequest(@NotBlank @Email @Size(max = 120) String email) {}
  record ResetRequest(@NotBlank @Size(max = 128) String token,
                      @NotBlank @Size(min = 8, max = 100) String newPassword) {}

  public PasswordResetController(PasswordResetService resetService) { this.resetService = resetService; }

  @PostMapping("/forgot-password")
  public Map<String, String> forgot(@Valid @RequestBody ForgotRequest request, HttpServletRequest servletRequest) {
    if (limited(servletRequest.getRemoteAddr())) return GENERIC_RESPONSE;
    try { resetService.requestReset(request.email()); }
    catch (RuntimeException ignored) { /* Keep responses identical for existing and unknown emails. */ }
    return GENERIC_RESPONSE;
  }

  @PostMapping("/reset-password")
  public Map<String, String> reset(@Valid @RequestBody ResetRequest request) {
    try { resetService.resetPassword(request.token(), request.newPassword()); }
    catch (IllegalArgumentException ex) {
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Reset link is invalid or expired");
    }
    return Map.of("message", "Password reset. You can now sign in.");
  }

  private boolean limited(String ip) {
    long now = System.currentTimeMillis();
    Deque<Long> queue = attempts.computeIfAbsent(ip, ignored -> new ArrayDeque<>());
    synchronized (queue) {
      while (!queue.isEmpty() && now - queue.peekFirst() > 900_000) queue.removeFirst();
      if (queue.size() >= 5) return true;
      queue.addLast(now);
      return false;
    }
  }
}
