package com.members.app;

import com.members.app.Models.BankAccount;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/bank-accounts")
public class BankAccountController {
  private final BankAccountService bankAccountService;

  public BankAccountController(BankAccountService bankAccountService) { this.bankAccountService = bankAccountService; }

  record CreateRequest(@NotBlank @Size(max = 120) String accountHolderName,
                       @NotBlank @Size(max = 50) String accountNumber,
                       @NotBlank @Size(max = 20) String ifscCode,
                       @NotBlank @Size(max = 120) String bankName,
                       @Size(max = 120) String branchName) {}

  record UpdateRequest(@NotBlank @Size(max = 120) String accountHolderName,
                       @NotBlank @Size(max = 50) String accountNumber,
                       @NotBlank @Size(max = 20) String ifscCode,
                       @NotBlank @Size(max = 120) String bankName,
                       @Size(max = 120) String branchName) {}

  record RejectRequest(@NotBlank @Size(max = 500) String rejectionReason) {}

  @PostMapping
  public BankAccount create(@Valid @RequestBody CreateRequest req, Authentication auth, HttpServletRequest request) {
    return bankAccountService.create(auth.getName(), req.accountHolderName(), req.accountNumber(),
        req.ifscCode(), req.bankName(), req.branchName(), auth.getName(), request.getRemoteAddr());
  }

  @PutMapping("/{id}")
  public BankAccount update(@PathVariable Long id, @Valid @RequestBody UpdateRequest req, Authentication auth, HttpServletRequest request) {
    return bankAccountService.update(auth.getName(), id, req.accountHolderName(), req.accountNumber(),
        req.ifscCode(), req.bankName(), req.branchName(), auth.getName(), request.getRemoteAddr());
  }

  @DeleteMapping("/{id}")
  public Map<String, String> delete(@PathVariable Long id, Authentication auth, HttpServletRequest request) {
    bankAccountService.delete(auth.getName(), id, auth.getName(), request.getRemoteAddr());
    return Map.of("status", "ok");
  }

  @GetMapping
  public List<BankAccount> myAccounts(Authentication auth) {
    return bankAccountService.getUserAccounts(auth.getName());
  }

  @GetMapping("/approved")
  public BankAccount approvedAccount(Authentication auth) {
    return bankAccountService.getApprovedAccount(auth.getName()).orElse(null);
  }

  // Admin endpoints
  @GetMapping("/admin/all")
  public List<BankAccount> allAccounts() {
    return bankAccountService.getAllAccounts();
  }

  @GetMapping("/admin/status/{status}")
  public List<BankAccount> accountsByStatus(@PathVariable BankAccount.Status status) {
    return bankAccountService.getAccountsByStatus(status);
  }

  @PostMapping("/admin/{id}/approve")
  public BankAccount approve(@PathVariable Long id, Authentication auth, HttpServletRequest request) {
    return bankAccountService.approve(id, auth.getName(), request.getRemoteAddr());
  }

  @PostMapping("/admin/{id}/block")
  public BankAccount block(@PathVariable Long id, Authentication auth, HttpServletRequest request) {
    return bankAccountService.block(id, auth.getName(), request.getRemoteAddr());
  }

  @PostMapping("/admin/{id}/reject")
  public BankAccount reject(@PathVariable Long id, @Valid @RequestBody RejectRequest req, Authentication auth, HttpServletRequest request) {
    return bankAccountService.reject(id, req.rejectionReason(), auth.getName(), request.getRemoteAddr());
  }
}