package com.members.app;

import com.members.app.Models.Transfer;
import com.members.app.Models.Wallet;
import jakarta.transaction.Transactional;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Service;

@Service
public class TransferService {
  private final Repos.Transfers transfers;
  private final Repos.Wallets wallets;
  private final Repos.Users users;
  private final WalletService walletService;
  private final AuditService auditService;

  public TransferService(Repos.Transfers transfers, Repos.Wallets wallets, Repos.Users users, WalletService walletService, AuditService auditService) {
    this.transfers = transfers; this.wallets = wallets; this.users = users; this.walletService = walletService; this.auditService = auditService;
  }

  @Transactional
  public Transfer initiateTransfer(String fromUserId, String toUserId, BigDecimal amount, String description, String actorId, String ipAddress) {
    if (fromUserId.equals(toUserId)) throw new IllegalArgumentException("Cannot transfer to yourself");
    if (amount.compareTo(BigDecimal.ZERO) <= 0) throw new IllegalArgumentException("Amount must be positive");

    var fromUser = users.findByUserId(fromUserId).orElseThrow(() -> new IllegalArgumentException("Sender not found"));
    var toUser = users.findByUserId(toUserId).orElseThrow(() -> new IllegalArgumentException("Recipient not found"));
    if (!fromUser.active) throw new IllegalArgumentException("Sender account is inactive");
    if (!toUser.active) throw new IllegalArgumentException("Recipient account is inactive");

    String referenceId = "TXN-" + UUID.randomUUID().toString().replace("-", "").substring(0, 16).toUpperCase();

    // Reserve the sender's demo balance at request time so concurrent pending transfers cannot overcommit it.
    walletService.debit(fromUserId, amount, "Transfer reserved for " + toUserId, referenceId, actorId, ipAddress);

    var transfer = new Transfer();
    transfer.fromUserId = fromUserId;
    transfer.toUserId = toUserId;
    transfer.amount = amount;
    transfer.status = Transfer.Status.PENDING;
    transfer.description = description;
    transfer.referenceId = referenceId;
    transfers.save(transfer);

    auditService.log(actorId, "TRANSFER_INITIATED", "transfer", transfer.id,
        java.util.Map.of("fromUserId", fromUserId, "toUserId", toUserId, "amount", amount, "description", description), ipAddress);
    return transfer;
  }

  @Transactional
  public Transfer completeTransfer(Long transferId, String actorId, String ipAddress) {
    var transfer = transfers.findByIdForUpdate(transferId).orElseThrow(() -> new IllegalArgumentException("Transfer not found"));
    if (transfer.status != Transfer.Status.PENDING) throw new IllegalArgumentException("Transfer is not pending");

    // The sender was debited when the request was created; approval only credits the recipient.
    walletService.credit(transfer.toUserId, transfer.amount, "Transfer from " + transfer.fromUserId, transfer.referenceId, actorId, ipAddress);

    transfer.status = Transfer.Status.COMPLETED;
    transfer.completedAt = Instant.now();
    transfers.save(transfer);

    auditService.log(actorId, "TRANSFER_COMPLETED", "transfer", transfer.id,
        java.util.Map.of("fromUserId", transfer.fromUserId, "toUserId", transfer.toUserId, "amount", transfer.amount), ipAddress);
    return transfer;
  }

  @Transactional
  public Transfer rejectTransfer(Long transferId, String actorId, String ipAddress) {
    var transfer = transfers.findByIdForUpdate(transferId).orElseThrow(() -> new IllegalArgumentException("Transfer not found"));
    if (transfer.status != Transfer.Status.PENDING) throw new IllegalArgumentException("Transfer is not pending");

    walletService.credit(transfer.fromUserId, transfer.amount, "Rejected transfer refund", transfer.referenceId + "-REFUND", actorId, ipAddress);
    transfer.status = Transfer.Status.REJECTED;
    transfer.completedAt = Instant.now();
    transfers.save(transfer);

    auditService.log(actorId, "TRANSFER_REJECTED", "transfer", transfer.id,
        java.util.Map.of("fromUserId", transfer.fromUserId, "toUserId", transfer.toUserId, "amount", transfer.amount), ipAddress);
    return transfer;
  }

  public List<Transfer> getSentTransfers(String userId) {
    return transfers.findByFromUserIdOrderByCreatedAtDesc(userId);
  }

  public List<Transfer> getReceivedTransfers(String userId) {
    return transfers.findByToUserIdOrderByCreatedAtDesc(userId);
  }

  public List<Transfer> getPendingTransfers() {
    return transfers.findByStatusOrderByCreatedAtDesc(Transfer.Status.PENDING);
  }

  public List<Transfer> getAllTransfers() {
    return transfers.findAll();
  }

  public Optional<Transfer> findByReferenceId(String referenceId) {
    return transfers.findByReferenceId(referenceId);
  }
}