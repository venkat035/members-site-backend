package com.members.app;

import com.members.app.Models.Transfer;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/transfers")
public class TransferController {
  private final TransferService transferService;

  public TransferController(TransferService transferService) { this.transferService = transferService; }

  record InitiateRequest(@NotBlank @Size(max = 30) String toUserId,
                         @NotNull @DecimalMin("0.01") BigDecimal amount,
                         @Size(max = 500) String description) {}

  @PostMapping
  public Transfer initiate(@Valid @RequestBody InitiateRequest req, Authentication auth, HttpServletRequest request) {
    return transferService.initiateTransfer(auth.getName(), req.toUserId(), req.amount(), req.description(), auth.getName(), request.getRemoteAddr());
  }

  @GetMapping("/sent")
  public List<Transfer> sent(Authentication auth) {
    return transferService.getSentTransfers(auth.getName());
  }

  @GetMapping("/received")
  public List<Transfer> received(Authentication auth) {
    return transferService.getReceivedTransfers(auth.getName());
  }

  @PostMapping("/admin/{id}/complete")
  public Transfer complete(@PathVariable Long id, Authentication auth, HttpServletRequest request) {
    return transferService.completeTransfer(id, auth.getName(), request.getRemoteAddr());
  }

  @PostMapping("/admin/{id}/reject")
  public Transfer reject(@PathVariable Long id, Authentication auth, HttpServletRequest request) {
    return transferService.rejectTransfer(id, auth.getName(), request.getRemoteAddr());
  }

  @GetMapping("/admin/pending")
  public List<Transfer> pending() {
    return transferService.getPendingTransfers();
  }

  @GetMapping("/admin/all")
  public List<Transfer> all() {
    return transferService.getAllTransfers();
  }
}