package com.members.app;

import com.members.app.Models.BankAccount;
import com.members.app.Models.Transaction;
import com.members.app.Models.WithdrawalRequest;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.transaction.Transactional;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;

@Service
public class WithdrawalService {
  private final Repos.WithdrawalRequests withdrawals;
  private final Repos.BankAccounts bankAccounts;
  private final Repos.Users users;
  private final WalletService walletService;
  private final AuditService auditService;

  public WithdrawalService(Repos.WithdrawalRequests withdrawals, Repos.BankAccounts bankAccounts, Repos.Users users,
                           WalletService walletService, AuditService auditService) {
    this.withdrawals = withdrawals; this.bankAccounts = bankAccounts; this.users = users;
    this.walletService = walletService; this.auditService = auditService;
  }

  @Transactional
  public WithdrawalRequest create(String userId, BigDecimal amount, Long bankAccountId, String actorId, String ipAddress) {
    var user = users.findByUserId(userId).orElseThrow(() -> new IllegalArgumentException("User not found"));
    if (!user.active) throw new IllegalArgumentException("Account is inactive");
    if (amount == null || amount.signum() <= 0) throw new IllegalArgumentException("Amount must be positive");

    BankAccount bankAccount = null;
    if (bankAccountId != null) {
      bankAccount = bankAccounts.findById(bankAccountId).orElseThrow(() -> new IllegalArgumentException("Bank account not found"));
      if (!bankAccount.userId.equals(userId)) throw new IllegalArgumentException("Bank account does not belong to user");
      if (bankAccount.status != BankAccount.Status.APPROVED) throw new IllegalArgumentException("Bank account is not approved");
    }

    var wr = new WithdrawalRequest();
    wr.userId = userId;
    wr.amount = amount;
    wr.status = WithdrawalRequest.Status.PENDING;
    wr.bankAccountId = bankAccountId;
    var saved = withdrawals.save(wr);

    // Reserve funds atomically when requested; insufficient funds rolls back the request as well.
    walletService.debit(userId, amount, "Withdrawal amount reserved", "WDR-" + saved.id, actorId, ipAddress);

    auditService.log(actorId, "WITHDRAWAL_CREATED", "withdrawal_request", saved.id,
        java.util.Map.of("userId", userId, "amount", amount, "bankAccountId", bankAccountId), ipAddress);
    return saved;
  }

  @Transactional
  public WithdrawalRequest approve(Long id, String adminNotes, String actorId, String ipAddress) {
    var wr = withdrawals.findByIdForUpdate(id).orElseThrow(() -> new IllegalArgumentException("Withdrawal request not found"));
    if (wr.status != WithdrawalRequest.Status.PENDING) throw new IllegalArgumentException("Request is not pending");

    wr.status = WithdrawalRequest.Status.APPROVED;
    wr.adminNotes = adminNotes;
    wr.processedAt = Instant.now();
    var saved = withdrawals.save(wr);

    auditService.log(actorId, "WITHDRAWAL_APPROVED", "withdrawal_request", saved.id,
        java.util.Map.of("userId", wr.userId, "amount", wr.amount, "adminNotes", adminNotes), ipAddress);
    return saved;
  }

  @Transactional
  public WithdrawalRequest reject(Long id, String rejectionReason, String actorId, String ipAddress) {
    var wr = withdrawals.findByIdForUpdate(id).orElseThrow(() -> new IllegalArgumentException("Withdrawal request not found"));
    if (wr.status != WithdrawalRequest.Status.PENDING) throw new IllegalArgumentException("Request is not pending");

    walletService.credit(wr.userId, wr.amount, "Rejected withdrawal refund", "WDR-" + id + "-REFUND", actorId, ipAddress);

    wr.status = WithdrawalRequest.Status.REJECTED;
    wr.rejectionReason = rejectionReason;
    wr.processedAt = Instant.now();
    var saved = withdrawals.save(wr);

    auditService.log(actorId, "WITHDRAWAL_REJECTED", "withdrawal_request", saved.id,
        java.util.Map.of("userId", wr.userId, "amount", wr.amount, "rejectionReason", rejectionReason), ipAddress);
    return saved;
  }

  @Transactional
  public WithdrawalRequest markPaid(Long id, String actorId, String ipAddress) {
    var wr = withdrawals.findByIdForUpdate(id).orElseThrow(() -> new IllegalArgumentException("Withdrawal request not found"));
    if (wr.status != WithdrawalRequest.Status.APPROVED) throw new IllegalArgumentException("Only approved requests can be marked paid");

    wr.status = WithdrawalRequest.Status.PAID;
    wr.processedAt = Instant.now();
    var saved = withdrawals.save(wr);

    auditService.log(actorId, "WITHDRAWAL_PAID", "withdrawal_request", saved.id,
        java.util.Map.of("userId", wr.userId, "amount", wr.amount), ipAddress);
    return saved;
  }

  public List<WithdrawalRequest> getUserWithdrawals(String userId) {
    return withdrawals.findByUserIdOrderByCreatedAtDesc(userId);
  }

  public List<WithdrawalRequest> getPendingWithdrawals() {
    return withdrawals.findByStatusOrderByCreatedAtDesc(WithdrawalRequest.Status.PENDING);
  }

  public List<WithdrawalRequest> getAllWithdrawals() {
    return withdrawals.findAll();
  }

  public List<WithdrawalRequest> getWithdrawalsByStatuses(List<WithdrawalRequest.Status> statuses) {
    return withdrawals.findByStatusInOrderByCreatedAtDesc(statuses);
  }
}