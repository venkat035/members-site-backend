package com.members.app;

import com.members.app.Models.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.util.*;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

/** Everything here requires ROLE_ADMIN (enforced in SecurityConfig123). */
@RestController
@RequestMapping("/api/admin")
public class AdminController {
  private static final String ROLE_ADMIN = "ADMIN";
  private static final String USER_NOT_FOUND = "User not found";
  record PageInput(@NotBlank @Pattern(regexp = "^(?!admin$|account$)[a-z0-9-]{1,40}$") String slug,
                   @NotBlank @Size(max = 120) String title,
                   @Size(max = 20000) String body, int sortOrder, boolean published) {}
  record PackageInput(@NotBlank @Size(max = 120) String title,
                       @Size(max = 10000) String description,
                       @Size(max = 40) String priceLabel, @Size(max = 500) String imageUrl,
                       int sortOrder, boolean active) {}
  record PostInput(@NotBlank @Size(max = 160) String title,
                   @Size(max = 20000) String body,
                   @Size(max = 500) String imageUrl, boolean published) {}
  record MemberStatusInput(boolean active) {}
  record MemberRoleInput(@NotBlank @Pattern(regexp = "^(ADMIN|USER)$") String role) {}
  record WalletAdjustInput(@NotNull @DecimalMin("0.01") BigDecimal amount, @NotBlank @Size(max = 500) String description) {}

  private static final Set<String> SETTING_KEYS =
      Set.of("site_title", "tagline", "logo_url", "thank_you_text", "contact_text");

  private final Repos.Pages pages;
  private final Repos.Packages packages;
  private final Repos.Posts posts;
  private final Repos.Settings settings;
  private final Repos.Users users;
  private final Repos.Wallets wallets;
  private final Repos.Transactions transactions;
  private final Repos.Transfers transfers;
  private final Repos.BankAccounts bankAccounts;
  private final Repos.WithdrawalRequests withdrawalRequests;
  private final Repos.DynamicSections dynamicSections;
  private final Repos.AuditLogs auditLogs;
  private final PasswordEncoder enc;
  private final PasswordResetService passwordResets;
  private final WalletService walletService;
  private final TransferService transferService;
  private final BankAccountService bankAccountService;
  private final WithdrawalService withdrawalService;
  private final DynamicSectionService sectionService;

  public AdminController(Repos.Pages pages, Repos.Packages packages, Repos.Posts posts,
                         Repos.Settings settings, Repos.Users users, Repos.Wallets wallets,
                         Repos.Transactions transactions, Repos.Transfers transfers,
                         Repos.BankAccounts bankAccounts, Repos.WithdrawalRequests withdrawalRequests,
                         Repos.DynamicSections dynamicSections, Repos.AuditLogs auditLogs,
                         PasswordEncoder enc, PasswordResetService passwordResets,
                         WalletService walletService, TransferService transferService,
                         BankAccountService bankAccountService, WithdrawalService withdrawalService,
                         DynamicSectionService sectionService) {
    this.pages = pages; this.packages = packages; this.posts = posts;
    this.settings = settings; this.users = users; this.wallets = wallets;
    this.transactions = transactions; this.transfers = transfers;
    this.bankAccounts = bankAccounts; this.withdrawalRequests = withdrawalRequests;
    this.dynamicSections = dynamicSections; this.auditLogs = auditLogs;
    this.enc = enc; this.passwordResets = passwordResets;
    this.walletService = walletService; this.transferService = transferService;
    this.bankAccountService = bankAccountService; this.withdrawalService = withdrawalService;
    this.sectionService = sectionService;
  }

  // ---- Pages
  @GetMapping("/pages") public List<Page> listPages() { return pages.findAllByOrderBySortOrderAsc(); }
  @PostMapping("/pages") public Page addPage(@Valid @RequestBody PageInput input) {
    var p = new Page(); apply(input, p); return pages.save(p);
  }
  @PutMapping("/pages/{id}") public Page editPage(@PathVariable Long id, @Valid @RequestBody PageInput input) {
    var p = pages.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Page not found"));
    apply(input, p); return pages.save(p);
  }
  @DeleteMapping("/pages/{id}") public void delPage(@PathVariable Long id) { pages.deleteById(id); }
  private void apply(PageInput input, Page p) {
    p.slug = input.slug(); p.title = input.title(); p.body = input.body() == null ? "" : input.body();
    p.sortOrder = input.sortOrder(); p.published = input.published();
  }

  // ---- Packages (display content only)
  @GetMapping("/packages") public List<PackageItem> listPackages() { return packages.findAllByOrderBySortOrderAsc(); }
  @PostMapping("/packages") public PackageItem addPackage(@Valid @RequestBody PackageInput input) {
    var p = new PackageItem(); apply(input, p); return packages.save(p);
  }
  @PutMapping("/packages/{id}") public PackageItem editPackage(@PathVariable Long id, @Valid @RequestBody PackageInput input) {
    var p = packages.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Package not found"));
    apply(input, p); return packages.save(p);
  }
  @DeleteMapping("/packages/{id}") public void delPackage(@PathVariable Long id) { packages.deleteById(id); }
  private void apply(PackageInput input, PackageItem p) {
    p.title = input.title(); p.description = input.description() == null ? "" : input.description();
    p.priceLabel = input.priceLabel() == null ? "" : input.priceLabel();
    p.imageUrl = input.imageUrl();
    p.sortOrder = input.sortOrder(); p.active = input.active();
  }

  // ---- Posts / announcements
  @GetMapping("/posts") public List<Post> listPosts() { return posts.findAllByOrderByCreatedAtDesc(); }
  @PostMapping("/posts") public Post addPost(@Valid @RequestBody PostInput input) {
    var p = new Post(); apply(input, p); p.createdAt = java.time.Instant.now(); return posts.save(p);
  }
  @PutMapping("/posts/{id}")
  public Post editPost(@PathVariable Long id, @Valid @RequestBody PostInput input) {
    var p = posts.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Post not found"));
    apply(input, p); return posts.save(p);
  }
  @DeleteMapping("/posts/{id}") public void delPost(@PathVariable Long id) { posts.deleteById(id); }
  private void apply(PostInput input, Post p) {
    p.title = input.title(); p.body = input.body() == null ? "" : input.body();
    p.imageUrl = input.imageUrl(); p.published = input.published();
  }

  // ---- Site settings (logo URL, tagline, thank-you text ...)
  @PutMapping("/settings")
  public Map<String, String> saveSettings(@RequestBody Map<String, String> m) {
    m.forEach((k, v) -> { if (SETTING_KEYS.contains(k)) settings.save(new SiteSetting(k, v == null ? "" : v)); });
    return ContentController.asMap(settings.findAll());
  }

  // ---- Users
  @GetMapping("/users") public List<AppUser> listUsers() { return users.findAllByOrderByCreatedAtDesc(); }

  @PatchMapping("/users/{id}/status")
  @Transactional
  public AppUser updateStatus(@PathVariable Long id, @Valid @RequestBody MemberStatusInput input,
                              Authentication auth) {
    var member = users.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, USER_NOT_FOUND));
    if (!input.active() && member.userId.equals(auth.getName()))
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "You cannot deactivate your own account");
    if (!input.active() && ROLE_ADMIN.equals(member.role) && member.active && users.lockActiveAdmins().size() <= 1)
      throw new ResponseStatusException(HttpStatus.CONFLICT, "The last active admin cannot be deactivated");
    member.active = input.active();
    AppUser saved = users.save(member);
    if (!saved.active) passwordResets.invalidateForUser(saved.userId);
    return saved;
  }

  @PutMapping("/users/{id}/role")
  @Transactional
  public AppUser updateRole(@PathVariable Long id, @Valid @RequestBody MemberRoleInput input,
                            Authentication auth) {
    var member = users.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, USER_NOT_FOUND));
    if (member.userId.equals(auth.getName()) && !ROLE_ADMIN.equals(input.role()))
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "You cannot remove your own admin role");
    if (member.active && ROLE_ADMIN.equals(member.role) && !ROLE_ADMIN.equals(input.role())
        && users.lockActiveAdmins().size() <= 1)
      throw new ResponseStatusException(HttpStatus.CONFLICT, "The last active admin cannot be demoted");
    member.role = input.role();
    return users.save(member);
  }

  /** Replaces e-mail based reset: the admin sets a temporary password for a member. */
  @PostMapping("/users/{id}/reset-password")
  public Map<String, String> reset(@PathVariable Long id, @RequestBody Map<String, String> b) {
    String pw = b.get("newPassword");
    if (pw == null || pw.length() < 8 || pw.length() > 100)
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Password must be 8-100 characters");
    var u = users.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, USER_NOT_FOUND));
    u.passwordHash = enc.encode(pw);
    users.save(u);
    passwordResets.invalidateForUser(u.userId);
    return Map.of("status", "ok");
  }

  // ---- Wallet Management
  @GetMapping("/wallets") public List<Wallet> listWallets() { return wallets.findAll(); }
  @GetMapping("/wallets/{userId}") public Wallet getWallet(@PathVariable String userId) {
    return wallets.findByUserId(userId).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Wallet not found"));
  }
  @GetMapping("/wallets/{userId}/transactions") public List<Transaction> getWalletTransactions(@PathVariable String userId) {
    return transactions.findByUserIdOrderByCreatedAtDesc(userId);
  }
  @PostMapping("/wallets/adjust")
  public Wallet adjustWallet(@RequestParam String userId, @Valid @RequestBody WalletAdjustInput input, Authentication auth, jakarta.servlet.http.HttpServletRequest request) {
    return walletService.adminAdjustBalance(userId, input.amount(), input.description(), auth.getName(), request.getRemoteAddr());
  }

  // ---- Transfer Management
  @GetMapping("/transfers") public List<Transfer> listTransfers() { return transfers.findAll(); }
  @GetMapping("/transfers/pending") public List<Transfer> pendingTransfers() { return transfers.findByStatusOrderByCreatedAtDesc(Transfer.Status.PENDING); }
  @PostMapping("/transfers/{id}/complete") public Transfer completeTransfer(@PathVariable Long id, Authentication auth, jakarta.servlet.http.HttpServletRequest request) {
    return transferService.completeTransfer(id, auth.getName(), request.getRemoteAddr());
  }
  @PostMapping("/transfers/{id}/reject") public Transfer rejectTransfer(@PathVariable Long id, Authentication auth, jakarta.servlet.http.HttpServletRequest request) {
    return transferService.rejectTransfer(id, auth.getName(), request.getRemoteAddr());
  }

  // ---- Bank Account Management
  @GetMapping("/bank-accounts") public List<BankAccount> listBankAccounts() { return bankAccountService.getAllAccounts(); }
  @GetMapping("/bank-accounts/status/{status}") public List<BankAccount> bankAccountsByStatus(@PathVariable BankAccount.Status status) {
    return bankAccountService.getAccountsByStatus(status);
  }
  @PostMapping("/bank-accounts/{id}/approve") public BankAccount approveBankAccount(@PathVariable Long id, Authentication auth, jakarta.servlet.http.HttpServletRequest request) {
    return bankAccountService.approve(id, auth.getName(), request.getRemoteAddr());
  }
  @PostMapping("/bank-accounts/{id}/block") public BankAccount blockBankAccount(@PathVariable Long id, Authentication auth, jakarta.servlet.http.HttpServletRequest request) {
    return bankAccountService.block(id, auth.getName(), request.getRemoteAddr());
  }
  @PostMapping("/bank-accounts/{id}/reject") public BankAccount rejectBankAccount(@PathVariable Long id, @RequestBody Map<String, String> body, Authentication auth, jakarta.servlet.http.HttpServletRequest request) {
    String reason = body.get("rejectionReason");
    if (reason == null || reason.isBlank()) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Rejection reason required");
    return bankAccountService.reject(id, reason, auth.getName(), request.getRemoteAddr());
  }

  // ---- Withdrawal Request Management
  @GetMapping("/withdrawals") public List<WithdrawalRequest> listWithdrawals() { return withdrawalRequests.findAll(); }
  @GetMapping("/withdrawals/pending") public List<WithdrawalRequest> pendingWithdrawals() { return withdrawalRequests.findByStatusOrderByCreatedAtDesc(WithdrawalRequest.Status.PENDING); }
  @PostMapping("/withdrawals/{id}/approve") public WithdrawalRequest approveWithdrawal(@PathVariable Long id, @RequestBody Map<String, String> body, Authentication auth, jakarta.servlet.http.HttpServletRequest request) {
    String notes = body.get("adminNotes");
    return withdrawalService.approve(id, notes, auth.getName(), request.getRemoteAddr());
  }
  @PostMapping("/withdrawals/{id}/reject") public WithdrawalRequest rejectWithdrawal(@PathVariable Long id, @RequestBody Map<String, String> body, Authentication auth, jakarta.servlet.http.HttpServletRequest request) {
    String reason = body.get("rejectionReason");
    if (reason == null || reason.isBlank()) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Rejection reason required");
    return withdrawalService.reject(id, reason, auth.getName(), request.getRemoteAddr());
  }
  @PostMapping("/withdrawals/{id}/paid") public WithdrawalRequest markWithdrawalPaid(@PathVariable Long id, Authentication auth, jakarta.servlet.http.HttpServletRequest request) {
    return withdrawalService.markPaid(id, auth.getName(), request.getRemoteAddr());
  }

  // ---- Dynamic Sections Management
  @GetMapping("/sections") public List<DynamicSection> listSections() { return dynamicSections.findAllByOrderBySortOrderAsc(); }
  @PostMapping("/sections") public DynamicSection createSection(@Valid @RequestBody DynamicSectionController.CreateRequest req, Authentication auth, jakarta.servlet.http.HttpServletRequest request) {
    var section = new DynamicSection();
    section.title = req.title(); section.description = req.description(); section.content = req.content();
    section.imageUrl = req.imageUrl(); section.bannerUrl = req.bannerUrl(); section.type = req.type();
    section.sortOrder = req.sortOrder(); section.published = req.published(); section.isSystem = false;
    return sectionService.create(section, auth.getName(), request.getRemoteAddr());
  }
  @PutMapping("/sections/{id}") public DynamicSection updateSection(@PathVariable Long id, @Valid @RequestBody DynamicSectionController.UpdateRequest req, Authentication auth, jakarta.servlet.http.HttpServletRequest request) {
    var section = new DynamicSection();
    section.title = req.title(); section.description = req.description(); section.content = req.content();
    section.imageUrl = req.imageUrl(); section.bannerUrl = req.bannerUrl(); section.type = req.type();
    section.sortOrder = req.sortOrder(); section.published = req.published();
    return sectionService.update(id, section, auth.getName(), request.getRemoteAddr());
  }
  @DeleteMapping("/sections/{id}") public Map<String, String> deleteSection(@PathVariable Long id, Authentication auth, jakarta.servlet.http.HttpServletRequest request) {
    sectionService.delete(id, auth.getName(), request.getRemoteAddr());
    return Map.of("status", "ok");
  }
  @PostMapping("/sections/reorder") public List<DynamicSection> reorderSections(@Valid @RequestBody DynamicSectionController.ReorderRequest req, Authentication auth, jakarta.servlet.http.HttpServletRequest request) {
    return sectionService.reorder(req.items(), auth.getName(), request.getRemoteAddr());
  }

  // ---- Audit Logs
  @GetMapping("/audit-logs") public List<AuditLog> listAuditLogs(@RequestParam(required = false) String userId,
                                                                   @RequestParam(required = false) String action,
                                                                   @RequestParam(required = false) String entityType,
                                                                   @RequestParam(required = false) Long entityId) {
    if (userId != null) return auditLogs.findByUserIdOrderByCreatedAtDesc(userId);
    if (action != null) return auditLogs.findByActionOrderByCreatedAtDesc(action);
    if (entityType != null && entityId != null) return auditLogs.findByEntityTypeAndEntityId(entityType, entityId);
    return auditLogs.findAll();
  }
}