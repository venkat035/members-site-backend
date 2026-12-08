// package com.members.app;

// import static org.junit.jupiter.api.Assertions.assertEquals;
// import static org.junit.jupiter.api.Assertions.assertThrows;

// import com.members.app.Models.AppUser;
// import java.math.BigDecimal;
// import java.util.UUID;
// import org.junit.jupiter.api.BeforeEach;
// import org.junit.jupiter.api.Test;
// import org.springframework.beans.factory.annotation.Autowired;
// import org.springframework.boot.test.context.SpringBootTest;
// import org.springframework.boot.test.mock.mockito.MockBean;
// import org.springframework.mail.javamail.JavaMailSender;
// import org.springframework.test.context.ActiveProfiles;
// import org.springframework.transaction.annotation.Transactional;

// @SpringBootTest(properties = {
//     "spring.datasource.url=jdbc:h2:mem:financial-safety;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
//     "spring.datasource.username=sa", "spring.datasource.password=",
//     "spring.jpa.hibernate.ddl-auto=create-drop", "spring.h2.console.enabled=false",
//     "app.jwt.secret=financial-safety-test-key-at-least-thirty-two-bytes",
//     "app.storage.type=local", "app.storage.local-directory=target/test-uploads",
//     "app.storage.public-base-url=http://localhost:8080/uploads",
//     "spring.mail.host=localhost", "app.mail.from=test@example.test"
// })
// @ActiveProfiles("dev")
// @Transactional
// class FinancialDemoSafetyTest {
//   @Autowired Repos.Users users;
//   @Autowired WalletService wallets;
//   @Autowired TransferService transfers;
//   @Autowired WithdrawalService withdrawals;
//   @MockBean JavaMailSender mailSender;

//   private AppUser sender;
//   private AppUser receiver;

//   @BeforeEach
//   void createMembers() {
//     sender = saveMember("sender");
//     receiver = saveMember("receiver");
//     wallets.getWallet(sender.userId);
//     wallets.getWallet(receiver.userId);
//   }

//   @Test
//   void debitRejectsOverspendingAndDoesNotMakeBalanceNegative() {
//     wallets.credit(sender.userId, new BigDecimal("25.00"), "Demo credit", "seed-1", "admin", "127.0.0.1");

//     assertThrows(IllegalArgumentException.class, () -> wallets.debit(sender.userId,
//         new BigDecimal("25.01"), "Too much", "debit-1", "admin", "127.0.0.1"));
//     assertEquals(new BigDecimal("25.00"), wallets.getWallet(sender.userId).balance);
//   }

//   @Test
//   void transferReservesFundsRefundsOnRejectAndCannotCompleteTwice() {
//     wallets.credit(sender.userId, new BigDecimal("100.00"), "Demo funding", "seed-2", "admin", "127.0.0.1");
//     var transfer = transfers.initiateTransfer(sender.userId, receiver.userId, new BigDecimal("40.00"),
//         "Demo transfer", sender.userId, "127.0.0.1");
//     assertEquals(new BigDecimal("60.00"), wallets.getWallet(sender.userId).balance);
//     assertEquals(new BigDecimal("0.00"), wallets.getWallet(receiver.userId).balance);

//     transfers.completeTransfer(transfer.id, "admin", "127.0.0.1");
//     assertEquals(new BigDecimal("60.00"), wallets.getWallet(sender.userId).balance);
//     assertEquals(new BigDecimal("40.00"), wallets.getWallet(receiver.userId).balance);
//     assertThrows(IllegalArgumentException.class, () -> transfers.completeTransfer(transfer.id, "admin", "127.0.0.1"));

//     var rejected = transfers.initiateTransfer(sender.userId, receiver.userId, new BigDecimal("10.00"),
//         "Demo rejected transfer", sender.userId, "127.0.0.1");
//     assertEquals(new BigDecimal("50.00"), wallets.getWallet(sender.userId).balance);
//     transfers.rejectTransfer(rejected.id, "admin", "127.0.0.1");
//     assertEquals(new BigDecimal("60.00"), wallets.getWallet(sender.userId).balance);
//     assertEquals(new BigDecimal("40.00"), wallets.getWallet(receiver.userId).balance);
//   }

//   @Test
//   void withdrawalReservesAtCreationRefundsOnRejectAndDoesNotDebitTwiceOnApproval() {
//     wallets.credit(sender.userId, new BigDecimal("100.00"), "Demo funding", "seed-3", "admin", "127.0.0.1");
//     var request = withdrawals.create(sender.userId, new BigDecimal("35.00"), null,
//         sender.userId, "127.0.0.1");
//     assertEquals(new BigDecimal("65.00"), wallets.getWallet(sender.userId).balance);
//     withdrawals.reject(request.id, "Demo rejection", "admin", "127.0.0.1");
//     assertEquals(new BigDecimal("100.00"), wallets.getWallet(sender.userId).balance);

//     var approved = withdrawals.create(sender.userId, new BigDecimal("20.00"), null,
//         sender.userId, "127.0.0.1");
//     withdrawals.approve(approved.id, "Demo approval", "admin", "127.0.0.1");
//     assertEquals(new BigDecimal("80.00"), wallets.getWallet(sender.userId).balance);
//     assertThrows(IllegalArgumentException.class, () -> withdrawals.approve(approved.id, "Again", "admin", "127.0.0.1"));
//     withdrawals.markPaid(approved.id, "admin", "127.0.0.1");
//     assertEquals(new BigDecimal("80.00"), wallets.getWallet(sender.userId).balance);
//   }

//   private AppUser saveMember(String prefix) {
//     var user = new AppUser();
//     user.userId = prefix + UUID.randomUUID().toString().replace("-", "").substring(0, 10);
//     user.displayName = prefix;
//     user.passwordHash = "test-hash";
//     user.role = "USER";
//     user.active = true;
//     return users.save(user);
//   }
// }
