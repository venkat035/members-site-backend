package com.members.app;

import com.members.app.Models.BankAccount;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.transaction.Transactional;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;

@Service
public class BankAccountService {
  private final Repos.BankAccounts bankAccounts;
  private final Repos.Users users;
  private final AuditService auditService;
  private final BankDataCrypto bankDataCrypto;

  public BankAccountService(Repos.BankAccounts bankAccounts, Repos.Users users, AuditService auditService,
                            BankDataCrypto bankDataCrypto) {
    this.bankAccounts = bankAccounts; this.users = users; this.auditService = auditService;
    this.bankDataCrypto = bankDataCrypto;
  }

  public BankAccount create(String userId, String accountHolderName, String accountNumber, String ifscCode, String bankName, String branchName, String actorId, String ipAddress) {
    var user = users.findByUserId(userId).orElseThrow(() -> new IllegalArgumentException("User not found"));
    if (bankAccounts.findByUserIdOrderByCreatedAtDesc(userId).stream()
      .anyMatch(existing -> accountNumber.equals(bankDataCrypto.decrypt(existing.encryptedAccountNumber)))) {
      throw new IllegalArgumentException("Account number already exists for this user");
    }
    var ba = new BankAccount();
    ba.userId = userId;
    ba.accountHolderName = accountHolderName;
    ba.accountNumber = accountNumber;
    ba.encryptedAccountNumber = bankDataCrypto.encrypt(accountNumber);
    ba.ifscCode = ifscCode;
    ba.bankName = bankName;
    ba.branchName = branchName;
    ba.status = BankAccount.Status.PENDING;
    var saved = bankAccounts.save(ba);

    auditService.log(actorId, "BANK_ACCOUNT_CREATED", "bank_account", saved.id,
        java.util.Map.of("userId", userId, "accountNumber", BankDataCrypto.mask(accountNumber), "bankName", bankName), ipAddress);
    return saved;
  }

  @Transactional
  public BankAccount update(String userId, Long id, String accountHolderName, String accountNumber, String ifscCode, String bankName, String branchName, String actorId, String ipAddress) {
    var ba = bankAccounts.findById(id).orElseThrow(() -> new IllegalArgumentException("Bank account not found"));
    hydrateAndEncryptLegacy(ba);
    if (!ba.userId.equals(userId)) throw new IllegalArgumentException("Not your bank account");
    if (ba.status == BankAccount.Status.APPROVED) throw new IllegalArgumentException("Cannot modify approved bank account");

    var oldValues = java.util.Map.of("accountHolderName", ba.accountHolderName, "accountNumber", BankDataCrypto.mask(ba.accountNumber),
        "ifscCode", ba.ifscCode, "bankName", ba.bankName, "branchName", ba.branchName);

    if (bankAccounts.findByUserIdOrderByCreatedAtDesc(userId).stream()
        .filter(existing -> !existing.id.equals(id))
        .anyMatch(existing -> accountNumber.equals(bankDataCrypto.decrypt(existing.encryptedAccountNumber)))) {
      throw new IllegalArgumentException("Account number already exists for this user");
    }

    ba.accountHolderName = accountHolderName;
    ba.accountNumber = accountNumber;
    ba.encryptedAccountNumber = bankDataCrypto.encrypt(accountNumber);
    ba.ifscCode = ifscCode;
    ba.bankName = bankName;
    ba.branchName = branchName;
    ba.updatedAt = java.time.Instant.now();
    var saved = bankAccounts.save(ba);

    var newValues = java.util.Map.of("accountHolderName", ba.accountHolderName, "accountNumber", BankDataCrypto.mask(ba.accountNumber),
        "ifscCode", ba.ifscCode, "bankName", ba.bankName, "branchName", ba.branchName);
    auditService.log(actorId, "BANK_ACCOUNT_UPDATED", "bank_account", saved.id, oldValues, newValues, ipAddress);
    return saved;
  }

  public void delete(String userId, Long id, String actorId, String ipAddress) {
    var ba = bankAccounts.findById(id).orElseThrow(() -> new IllegalArgumentException("Bank account not found"));
    hydrateAndEncryptLegacy(ba);
    if (!ba.userId.equals(userId)) throw new IllegalArgumentException("Not your bank account");
    if (ba.status == BankAccount.Status.APPROVED) throw new IllegalArgumentException("Cannot delete approved bank account");
    bankAccounts.deleteById(id);
    auditService.log(actorId, "BANK_ACCOUNT_DELETED", "bank_account", id,
        java.util.Map.of("userId", userId, "accountNumber", BankDataCrypto.mask(bankDataCrypto.decrypt(ba.encryptedAccountNumber))), ipAddress);
  }

  public List<BankAccount> getUserAccounts(String userId) {
    return revealForOwnerView(bankAccounts.findByUserIdOrderByCreatedAtDesc(userId));
  }

  public Optional<BankAccount> getApprovedAccount(String userId) {
    return bankAccounts.findByUserIdOrderByCreatedAtDesc(userId).stream()
        .filter(a -> a.status == BankAccount.Status.APPROVED)
        .map(account -> revealForOwnerView(List.of(account)).get(0)).findFirst();
  }

  // Admin methods
  public List<BankAccount> getAllAccounts() {
    return revealForOwnerView(bankAccounts.findAll());
  }

  public List<BankAccount> getAccountsByStatus(BankAccount.Status status) {
    return revealForOwnerView(bankAccounts.findByStatusOrderByCreatedAtDesc(status));
  }

  @Transactional
  public BankAccount approve(Long id, String actorId, String ipAddress) {
    var ba = bankAccounts.findById(id).orElseThrow(() -> new IllegalArgumentException("Bank account not found"));
    hydrateAndEncryptLegacy(ba);
    if (ba.status != BankAccount.Status.PENDING) throw new IllegalArgumentException("Only pending accounts can be approved");
    ba.status = BankAccount.Status.APPROVED;
    ba.updatedAt = java.time.Instant.now();
    var saved = bankAccounts.save(ba);
    auditService.log(actorId, "BANK_ACCOUNT_APPROVED", "bank_account", saved.id,
        java.util.Map.of("userId", ba.userId, "accountNumber", BankDataCrypto.mask(bankDataCrypto.decrypt(ba.encryptedAccountNumber))), ipAddress);
    saved.accountNumber = bankDataCrypto.decrypt(saved.encryptedAccountNumber);
    return saved;
  }

  @Transactional
  public BankAccount block(Long id, String actorId, String ipAddress) {
    var ba = bankAccounts.findById(id).orElseThrow(() -> new IllegalArgumentException("Bank account not found"));
    hydrateAndEncryptLegacy(ba);
    ba.status = BankAccount.Status.BLOCKED;
    ba.updatedAt = java.time.Instant.now();
    var saved = bankAccounts.save(ba);
    auditService.log(actorId, "BANK_ACCOUNT_BLOCKED", "bank_account", saved.id,
        java.util.Map.of("userId", ba.userId, "accountNumber", BankDataCrypto.mask(bankDataCrypto.decrypt(ba.encryptedAccountNumber))), ipAddress);
    saved.accountNumber = bankDataCrypto.decrypt(saved.encryptedAccountNumber);
    return saved;
  }

  @Transactional
  public BankAccount reject(Long id, String rejectionReason, String actorId, String ipAddress) {
    var ba = bankAccounts.findById(id).orElseThrow(() -> new IllegalArgumentException("Bank account not found"));
    hydrateAndEncryptLegacy(ba);
    ba.status = BankAccount.Status.REJECTED;
    ba.rejectionReason = rejectionReason;
    ba.updatedAt = java.time.Instant.now();
    var saved = bankAccounts.save(ba);
    auditService.log(actorId, "BANK_ACCOUNT_REJECTED", "bank_account", saved.id,
        java.util.Map.of("userId", ba.userId, "accountNumber", BankDataCrypto.mask(bankDataCrypto.decrypt(ba.encryptedAccountNumber)), "rejectionReason", rejectionReason), ipAddress);
    saved.accountNumber = bankDataCrypto.decrypt(saved.encryptedAccountNumber);
    return saved;
  }

  private List<BankAccount> revealForOwnerView(List<BankAccount> accounts) {
    accounts.forEach(this::hydrateAndEncryptLegacy);
    return accounts;
  }

  private void hydrateAndEncryptLegacy(BankAccount account) {
    String stored = account.encryptedAccountNumber;
    account.accountNumber = bankDataCrypto.decrypt(stored);
    if (!bankDataCrypto.isEncrypted(stored)) {
      account.encryptedAccountNumber = bankDataCrypto.encrypt(account.accountNumber);
      bankAccounts.save(account);
    }
  }
}