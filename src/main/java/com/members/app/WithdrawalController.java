package com.members.app;

import com.members.app.Models.WithdrawalRequest;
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
@RequestMapping("/api/withdrawals")
public class WithdrawalController {
  private final WithdrawalService withdrawalService;

  public WithdrawalController(WithdrawalService withdrawalService) { this.withdrawalService = withdrawalService; }

  record CreateRequest(@NotNull @DecimalMin("0.01") BigDecimal amount, Long bankAccountId) {}
  record ApproveRequest(@Size(max = 500) String adminNotes) {}
  record RejectRequest(@NotBlank @Size(max = 500) String rejectionReason) {}

  @PostMapping
  public WithdrawalRequest create(@Valid @RequestBody CreateRequest req, Authentication auth, HttpServletRequest request) {
    return withdrawalService.create(auth.getName(), req.amount(), req.bankAccountId(), auth.getName(), request.getRemoteAddr());
  }

  @GetMapping
  public List<WithdrawalRequest> myWithdrawals(Authentication auth) {
    return withdrawalService.getUserWithdrawals(auth.getName());
  }

  @PostMapping("/admin/{id}/approve")
  public WithdrawalRequest approve(@PathVariable Long id, @Valid @RequestBody ApproveRequest req, Authentication auth, HttpServletRequest request) {
    return withdrawalService.approve(id, req.adminNotes(), auth.getName(), request.getRemoteAddr());
  }

  @PostMapping("/admin/{id}/reject")
  public WithdrawalRequest reject(@PathVariable Long id, @Valid @RequestBody RejectRequest req, Authentication auth, HttpServletRequest request) {
    return withdrawalService.reject(id, req.rejectionReason(), auth.getName(), request.getRemoteAddr());
  }

  @PostMapping("/admin/{id}/paid")
  public WithdrawalRequest markPaid(@PathVariable Long id, Authentication auth, HttpServletRequest request) {
    return withdrawalService.markPaid(id, auth.getName(), request.getRemoteAddr());
  }

  @GetMapping("/admin/pending")
  public List<WithdrawalRequest> pending() {
    return withdrawalService.getPendingWithdrawals();
  }

  @GetMapping("/admin/all")
  public List<WithdrawalRequest> all() {
    return withdrawalService.getAllWithdrawals();
  }
}