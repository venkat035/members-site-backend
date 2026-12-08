package com.members.app;

import com.members.app.Models.Transaction;
import com.members.app.Models.Wallet;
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
@RequestMapping("/api/wallet")
public class WalletController {
  private final WalletService walletService;

  public WalletController(WalletService walletService) { this.walletService = walletService; }

  record AdjustRequest(@NotNull @DecimalMin("0.01") BigDecimal amount, @NotBlank @Size(max = 500) String description) {}

  @GetMapping("/me")
  public Wallet myWallet(Authentication auth) {
    return walletService.getWallet(auth.getName());
  }

  @GetMapping("/me/transactions")
  public List<Transaction> myTransactions(Authentication auth) {
    return walletService.getTransactions(auth.getName());
  }

  @GetMapping("/me/transactions/{type}")
  public List<Transaction> myTransactionsByType(Authentication auth, @PathVariable Transaction.Type type) {
    return walletService.getTransactionsByType(auth.getName(), type);
  }

  @PostMapping("/admin/adjust")
  public Wallet adminAdjust(@Valid @RequestBody AdjustRequest req, Authentication auth, HttpServletRequest request) {
    String targetUserId = request.getParameter("userId");
    if (targetUserId == null || targetUserId.isBlank()) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "userId parameter required");
    return walletService.adminAdjustBalance(targetUserId, req.amount(), req.description(), auth.getName(), request.getRemoteAddr());
  }

  @GetMapping("/admin/all")
  public List<Wallet> allWallets() {
    return walletService.getAllWallets();
  }

  @GetMapping("/admin/transactions/{userId}")
  public List<Transaction> userTransactions(@PathVariable String userId) {
    return walletService.getTransactions(userId);
  }
}