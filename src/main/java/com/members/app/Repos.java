package com.members.app;

import com.members.app.Models.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import jakarta.persistence.LockModeType;

public class Repos {
  public interface Users extends JpaRepository<AppUser, Long> {
    Optional<AppUser> findByUserId(String userId);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select u from AppUser u where u.userId = ?1")
    Optional<AppUser> findByUserIdForUpdate(String userId);
    List<AppUser> findByEmailIgnoreCase(String email);
    boolean existsByUserId(String userId);
    boolean existsByRole(String role);
    long countByRoleAndActiveTrue(String role);
    List<AppUser> findAllByOrderByCreatedAtDesc();
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select u from AppUser u where u.role = 'ADMIN' and u.active = true")
    List<AppUser> lockActiveAdmins();
  }
  public interface Pages extends JpaRepository<Page, Long> {
    List<Page> findByPublishedTrueOrderBySortOrderAsc();
    List<Page> findAllByOrderBySortOrderAsc();
  }
  public interface Packages extends JpaRepository<PackageItem, Long> {
    List<PackageItem> findByActiveTrueOrderBySortOrderAsc();
    List<PackageItem> findAllByOrderBySortOrderAsc();
  }
  public interface Posts extends JpaRepository<Post, Long> {
    List<Post> findByPublishedTrueOrderByCreatedAtDesc();
    List<Post> findAllByOrderByCreatedAtDesc();
  }
  public interface Settings extends JpaRepository<SiteSetting, String> {}
  public interface PasswordResetTokens extends JpaRepository<PasswordResetToken, Long> {
    Optional<PasswordResetToken> findByTokenHashAndUsedAtIsNullAndExpiresAtAfter(String tokenHash, java.time.Instant now);
    long deleteByUserId(String userId);
  }

  // ============ WALLET REPOSITORIES ============
  public interface Wallets extends JpaRepository<Wallet, Long> {
    Optional<Wallet> findByUserId(String userId);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select w from Wallet w where w.userId = ?1")
    Optional<Wallet> findByUserIdForUpdate(String userId);
  }

  public interface Transactions extends JpaRepository<Transaction, Long> {
    List<Transaction> findByUserIdOrderByCreatedAtDesc(String userId);
    List<Transaction> findByUserIdAndTypeOrderByCreatedAtDesc(String userId, Transaction.Type type);
    List<Transaction> findByReferenceId(String referenceId);
  }

  // ============ TRANSFER REPOSITORIES ============
  public interface Transfers extends JpaRepository<Transfer, Long> {
    List<Transfer> findByFromUserIdOrderByCreatedAtDesc(String userId);
    List<Transfer> findByToUserIdOrderByCreatedAtDesc(String userId);
    List<Transfer> findByStatusOrderByCreatedAtDesc(Transfer.Status status);
    Optional<Transfer> findByReferenceId(String referenceId);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select t from Transfer t where t.id = ?1")
    Optional<Transfer> findByIdForUpdate(Long id);
  }

  // ============ BANK ACCOUNT REPOSITORIES ============
  public interface BankAccounts extends JpaRepository<BankAccount, Long> {
    List<BankAccount> findByUserIdOrderByCreatedAtDesc(String userId);
    List<BankAccount> findByStatusOrderByCreatedAtDesc(BankAccount.Status status);
  }

  // ============ WITHDRAWAL REQUEST REPOSITORIES ============
  public interface WithdrawalRequests extends JpaRepository<WithdrawalRequest, Long> {
    List<WithdrawalRequest> findByUserIdOrderByCreatedAtDesc(String userId);
    List<WithdrawalRequest> findByStatusOrderByCreatedAtDesc(WithdrawalRequest.Status status);
    List<WithdrawalRequest> findByStatusInOrderByCreatedAtDesc(List<WithdrawalRequest.Status> statuses);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select w from WithdrawalRequest w where w.id = ?1")
    Optional<WithdrawalRequest> findByIdForUpdate(Long id);
  }

  // ============ DYNAMIC SECTIONS REPOSITORIES ============
  public interface DynamicSections extends JpaRepository<DynamicSection, Long> {
    List<DynamicSection> findByPublishedTrueOrderBySortOrderAsc();
    List<DynamicSection> findAllByOrderBySortOrderAsc();
    List<DynamicSection> findByTypeOrderBySortOrderAsc(DynamicSection.SectionType type);
    long countByType(DynamicSection.SectionType type);
  }

  // ============ AUDIT LOG REPOSITORIES ============
  public interface AuditLogs extends JpaRepository<AuditLog, Long> {
    List<AuditLog> findByUserIdOrderByCreatedAtDesc(String userId);
    List<AuditLog> findByEntityTypeAndEntityId(String entityType, Long entityId);
    List<AuditLog> findByActionOrderByCreatedAtDesc(String action);
    List<AuditLog> findByCreatedAtBetweenOrderByCreatedAtDesc(Instant start, Instant end);
  }
}