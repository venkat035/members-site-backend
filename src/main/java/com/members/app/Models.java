package com.members.app;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;

/** All JPA entities. Column names follow Spring's snake_case mapping (sortOrder -> sort_order). */
public class Models {
  private Models() {}

  @Entity(name = "AppUser") @Table(name = "users")
  public static class AppUser {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id;
    @Column(unique = true, nullable = false, length = 30) public String userId;
    @Column(length = 120) public String email;
    @JsonIgnore @Column(nullable = false, length = 100) public String passwordHash;
    @Column(nullable = false, length = 10) public String role = "USER";
    @Column(nullable = false, columnDefinition = "boolean default true") public boolean active = true;
    @Column(length = 60) public String displayName;
    public Instant createdAt = Instant.now();
  }

  @Entity(name = "Page") @Table(name = "pages")
  public static class Page {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id;
    @Column(unique = true, nullable = false, length = 40) public String slug;
    @Column(nullable = false, length = 120) public String title;
    @Column(columnDefinition = "text") public String body = "";
    public int sortOrder;
    public boolean published = true;
  }

  @Entity(name = "PackageItem") @Table(name = "packages")
  public static class PackageItem {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id;
    @Column(nullable = false, length = 120) public String title;
    @Column(columnDefinition = "text") public String description = "";
    @Column(length = 40) public String priceLabel = "";
    @Column(length = 500) public String imageUrl;
    public int sortOrder;
    public boolean active = true;
  }

  @Entity(name = "Post") @Table(name = "posts")
  public static class Post {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id;
    @Column(nullable = false, length = 160) public String title;
    @Column(columnDefinition = "text") public String body = "";
    @Column(length = 500) public String imageUrl;
    public Instant createdAt = Instant.now();
    public boolean published = true;
  }

  @Entity(name = "SiteSetting") @Table(name = "site_settings")
  public static class SiteSetting {
    @Id @Column(length = 40) public String name;
    @Column(columnDefinition = "text") public String val = "";
    public SiteSetting() {}
    public SiteSetting(String name, String val) { this.name = name; this.val = val; }
  }

  @Entity(name = "PasswordResetToken") @Table(name = "password_reset_tokens")
  public static class PasswordResetToken {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id;
    @Column(nullable = false, length = 30) public String userId;
    @Column(nullable = false, unique = true, length = 64) public String tokenHash;
    @Column(nullable = false) public Instant expiresAt;
    public Instant usedAt;
    @Column(nullable = false) public Instant createdAt = Instant.now();
  }

  // ============ WALLET MODULE ============
  @Entity(name = "Wallet") @Table(name = "wallets")
  public static class Wallet {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id;
    @Column(unique = true, nullable = false, length = 30) public String userId;
    @Column(nullable = false, precision = 19, scale = 2) public BigDecimal balance = BigDecimal.ZERO;
    @Column(nullable = false) public Instant updatedAt = Instant.now();
    public Instant createdAt = Instant.now();
  }

  @Entity(name = "Transaction") @Table(name = "transactions")
  public static class Transaction {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id;
    @Column(nullable = false, length = 30) public String userId;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 10) public Type type;
    @Column(nullable = false, precision = 19, scale = 2) public BigDecimal amount;
    @Column(nullable = false, precision = 19, scale = 2) public BigDecimal balanceAfter;
    @Column(columnDefinition = "text") public String description;
    @Column(length = 100) public String referenceId;
    @Column(nullable = false) public Instant createdAt = Instant.now();

    public enum Type { CREDIT, DEBIT }
  }

  // ============ TRANSFER MODULE ============
  @Entity(name = "Transfer") @Table(name = "transfers")
  public static class Transfer {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id;
    @Column(nullable = false, length = 30) public String fromUserId;
    @Column(nullable = false, length = 30) public String toUserId;
    @Column(nullable = false, precision = 19, scale = 2) public BigDecimal amount;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 20) public Status status = Status.PENDING;
    @Column(columnDefinition = "text") public String description;
    @Column(unique = true, length = 100) public String referenceId;
    public Instant createdAt = Instant.now();
    public Instant completedAt;

    public enum Status { PENDING, COMPLETED, FAILED, REJECTED }
  }

  // ============ BANK ACCOUNT MODULE ============
  @Entity(name = "BankAccount") @Table(name = "bank_accounts")
  public static class BankAccount {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id;
    @Column(nullable = false, length = 30) public String userId;
    @Column(nullable = false, length = 120) public String accountHolderName;
    @JsonIgnore @Column(name = "account_number", nullable = false, length = 200) public String encryptedAccountNumber;
    @JsonIgnore @Transient public String accountNumber;
    @Column(nullable = false, length = 20) public String ifscCode;
    @Column(nullable = false, length = 120) public String bankName;
    @Column(length = 120) public String branchName;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 20) public Status status = Status.PENDING;
    @Column(columnDefinition = "text") public String rejectionReason;
    public Instant createdAt = Instant.now();
    public Instant updatedAt = Instant.now();

    @com.fasterxml.jackson.annotation.JsonProperty("accountNumber")
    @com.fasterxml.jackson.annotation.JsonIgnore(false)
    public String maskedAccountNumber() { return BankDataCrypto.mask(accountNumber); }

    public enum Status { PENDING, APPROVED, BLOCKED, REJECTED }
  }

  // ============ WITHDRAWAL REQUEST MODULE ============
  @Entity(name = "WithdrawalRequest") @Table(name = "withdrawal_requests")
  public static class WithdrawalRequest {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id;
    @Column(nullable = false, length = 30) public String userId;
    @Column(nullable = false, precision = 19, scale = 2) public BigDecimal amount;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 20) public Status status = Status.PENDING;
    public Long bankAccountId;
    @Column(columnDefinition = "text") public String adminNotes;
    @Column(columnDefinition = "text") public String rejectionReason;
    public Instant createdAt = Instant.now();
    public Instant processedAt;

    public enum Status { PENDING, APPROVED, REJECTED, PAID }
  }

  // ============ DYNAMIC SECTIONS MODULE ============
  @Entity(name = "DynamicSection") @Table(name = "dynamic_sections")
  public static class DynamicSection {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id;
    @Column(nullable = false, length = 160) public String title;
    @Column(columnDefinition = "text") public String description;
    @Column(columnDefinition = "text") public String content;
    @Column(length = 500) public String imageUrl;
    @Column(length = 500) public String bannerUrl;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 30) public SectionType type = SectionType.CONTENT;
    public int sortOrder;
    @Column(nullable = false) public boolean published = true;
    public boolean isSystem = false;
    public Instant createdAt = Instant.now();
    public Instant updatedAt = Instant.now();

    public enum SectionType {
      HERO_BANNER,
      COMPANY_INTRO,
      PACKAGES,
      REFERRAL_INFO,
      LEVEL_INCOME,
      BONANZA_INFO,
      SUCCESS_STORIES,
      ANNOUNCEMENTS,
      CONTACT_INFO,
      FOOTER,
      CONTENT,
      CUSTOM
    }
  }

  // ============ AUDIT LOGS MODULE ============
  @Entity(name = "AuditLog") @Table(name = "audit_logs")
  public static class AuditLog {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id;
    @Column(length = 30) public String userId;
    @Column(nullable = false, length = 100) public String action;
    @Column(length = 50) public String entityType;
    public Long entityId;
    @Column(columnDefinition = "text") public String oldValues;
    @Column(columnDefinition = "text") public String newValues;
    @Column(length = 45) public String ipAddress;
    @Column(columnDefinition = "text") public String userAgent;
    @Column(nullable = false) public Instant createdAt = Instant.now();
  }

}