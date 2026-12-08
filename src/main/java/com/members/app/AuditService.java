package com.members.app;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.members.app.Models.AuditLog;
import jakarta.servlet.http.HttpServletRequest;
import java.time.Instant;
import java.util.Map;
import org.springframework.stereotype.Service;

@Service
public class AuditService {
  private final Repos.AuditLogs auditLogs;
  private final ObjectMapper mapper = new ObjectMapper();

  public AuditService(Repos.AuditLogs auditLogs) { this.auditLogs = auditLogs; }

  public void log(String userId, String action, String entityType, Long entityId, Map<String, ?> oldValues, Map<String, ?> newValues, String ipAddress, String userAgent) {
    var log = new AuditLog();
    log.userId = userId;
    log.action = action;
    log.entityType = entityType;
    log.entityId = entityId;
    log.ipAddress = ipAddress;
    log.userAgent = userAgent;
    log.createdAt = Instant.now();
    try {
      log.oldValues = oldValues != null ? mapper.writeValueAsString(oldValues) : null;
      log.newValues = newValues != null ? mapper.writeValueAsString(newValues) : null;
    } catch (Exception ignored) {}
    auditLogs.save(log);
  }

  public void log(String userId, String action, String entityType, Long entityId, Map<String, ?> newValues, String ipAddress) {
    log(userId, action, entityType, entityId, null, newValues, ipAddress, null);
  }

  public void log(String userId, String action, String entityType, Long entityId,
                  Map<String, ?> oldValues, Map<String, ?> newValues, String ipAddress) {
    log(userId, action, entityType, entityId, oldValues, newValues, ipAddress, null);
  }

  public void log(String userId, String action, String entityType, Long entityId,
                  Map<String, ?> newValues, String ipAddress, String userAgent) {
    log(userId, action, entityType, entityId, null, newValues, ipAddress, userAgent);
  }

  public void log(HttpServletRequest request, String action, String entityType, Long entityId, Map<String, ?> newValues) {
    String ip = request != null ? request.getRemoteAddr() : null;
    String ua = request != null ? request.getHeader("User-Agent") : null;
    String userId = request != null && request.getUserPrincipal() != null ? request.getUserPrincipal().getName() : null;
    log(userId, action, entityType, entityId, newValues, ip, ua);
  }
}