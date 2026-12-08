package com.members.app;

import com.members.app.Models.Transaction;
import com.members.app.Models.Wallet;
import jakarta.annotation.PostConstruct;
import jakarta.transaction.Transactional;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.beans.factory.config.ConfigurableListableBeanFactory;
import org.springframework.stereotype.Service;

@Service
public class WalletService {
  private final Repos.Wallets wallets;
  private final Repos.Transactions transactions;
  private final Repos.Users users;
  private final AuditService auditService;
  private WalletService self;

  public WalletService(Repos.Wallets wallets, Repos.Transactions transactions, Repos.Users users, AuditService auditService) {
    this.wallets = wallets; this.transactions = transactions; this.users = users; this.auditService = auditService;
  }

  @PostConstruct
  void initSelfReference() {
    this.self = this;
  }

  public Wallet getOrCreateWallet(String userId) {
    users.findByUserIdForUpdate(userId).filter(user -> user.active)
        .orElseThrow(() -> new IllegalArgumentException("Active user not found"));
    return wallets.findByUserId(userId).orElseGet(() -> {
      var wallet = new Wallet();
      wallet.userId = userId;
      wallet.balance = BigDecimal.ZERO;
      return wallets.save(wallet);
    });
  }

  @Transactional
  public Wallet getWallet(String userId) {
    return getOrCreateWallet(userId);
  }

  @Transactional
  public Wallet credit(String userId, BigDecimal amount, String description, String referenceId, String actorId, String ipAddress) {
    if (amount.compareTo(BigDecimal.ZERO) <= 0) throw new IllegalArgumentException("Amount must be positive");
    users.findByUserIdForUpdate(userId).filter(user -> user.active)
        .orElseThrow(() -> new IllegalArgumentException("Active user not found"));
    var wallet = wallets.findByUserIdForUpdate(userId).orElseGet(() -> {
      var w = new Wallet(); w.userId = userId; w.balance = BigDecimal.ZERO; return wallets.save(w);
    });
    var oldBalance = wallet.balance;
    wallet.balance = wallet.balance.add(amount);
    wallet.updatedAt = Instant.now();
    wallets.save(wallet);

    var tx = new Transaction();
    tx.userId = userId; tx.type = Transaction.Type.CREDIT; tx.amount = amount;
    tx.balanceAfter = wallet.balance; tx.description = description; tx.referenceId = referenceId;
    transactions.save(tx);

    auditService.log(actorId, "WALLET_CREDIT", "wallet", wallet.id, null, 
        java.util.Map.of("userId", userId, "amount", amount, "balanceAfter", wallet.balance, "description", description), ipAddress);
    return wallet;
  }

  @Transactional
  public Wallet debit(String userId, BigDecimal amount, String description, String referenceId, String actorId, String ipAddress) {
    if (amount.compareTo(BigDecimal.ZERO) <= 0) throw new IllegalArgumentException("Amount must be positive");
    users.findByUserIdForUpdate(userId).filter(user -> user.active)
        .orElseThrow(() -> new IllegalArgumentException("Active user not found"));
    var wallet = wallets.findByUserIdForUpdate(userId).orElseThrow(() -> new IllegalArgumentException("Wallet not found"));
    if (wallet.balance.compareTo(amount) < 0) throw new IllegalArgumentException("Insufficient balance");
    var oldBalance = wallet.balance;
    wallet.balance = wallet.balance.subtract(amount);
    wallet.updatedAt = Instant.now();
    wallets.save(wallet);

    var tx = new Transaction();
    tx.userId = userId; tx.type = Transaction.Type.DEBIT; tx.amount = amount;
    tx.balanceAfter = wallet.balance; tx.description = description; tx.referenceId = referenceId;
    transactions.save(tx);

    auditService.log(actorId, "WALLET_DEBIT", "wallet", wallet.id, null,
        java.util.Map.of("userId", userId, "amount", amount, "balanceAfter", wallet.balance, "description", description), ipAddress);
    return wallet;
  }

  public List<Transaction> getTransactions(String userId) {
    return transactions.findByUserIdOrderByCreatedAtDesc(userId);
  }

  public List<Transaction> getTransactionsByType(String userId, Transaction.Type type) {
    return transactions.findByUserIdAndTypeOrderByCreatedAtDesc(userId, type);
  }

  @Transactional
  public Wallet adminAdjustBalance(String targetUserId, BigDecimal amount, String description, String adminId, String ipAddress) {
    if (amount.compareTo(BigDecimal.ZERO) > 0) {
      return self.credit(targetUserId, amount, description, "ADMIN-" + UUID.randomUUID(), adminId, ipAddress);
    } else {
      return self.debit(targetUserId, amount.abs(), description, "ADMIN-" + UUID.randomUUID(), adminId, ipAddress);
    }
  }

  public List<Wallet> getAllWallets() {
    return wallets.findAll();
  }
}