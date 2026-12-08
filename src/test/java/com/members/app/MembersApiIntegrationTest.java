// package com.members.app;

// import static org.hamcrest.Matchers.hasItem;
// import static org.junit.jupiter.api.Assertions.assertNotEquals;
// import static org.mockito.Mockito.verify;
// import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
// import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
// import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
// import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
// import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
// import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
// import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
// import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// import com.fasterxml.jackson.databind.JsonNode;
// import com.fasterxml.jackson.databind.ObjectMapper;
// import com.members.app.Models.AppUser;
// import com.members.app.Models.BankAccount;
// import com.members.app.Models.DynamicSection;
// import com.members.app.Models.Transaction;
// import com.members.app.Models.Transfer;
// import com.members.app.Models.Wallet;
// import com.members.app.Models.WithdrawalRequest;
// import java.awt.image.BufferedImage;
// import java.io.ByteArrayOutputStream;
// import java.math.BigDecimal;
// import java.util.List;
// import java.util.Map;
// import java.util.UUID;
// import javax.imageio.ImageIO;
// import org.junit.jupiter.api.BeforeEach;
// import org.junit.jupiter.api.Test;
// import org.mockito.ArgumentCaptor;
// import org.springframework.beans.factory.annotation.Autowired;
// import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
// import org.springframework.boot.test.context.SpringBootTest;
// import org.springframework.boot.test.mock.mockito.MockBean;
// import org.springframework.http.MediaType;
// import org.springframework.mail.SimpleMailMessage;
// import org.springframework.mail.javamail.JavaMailSender;
// import org.springframework.test.context.ActiveProfiles;
// import org.springframework.test.web.servlet.MockMvc;
// import org.springframework.mock.web.MockMultipartFile;
// import org.springframework.security.crypto.password.PasswordEncoder;

// @SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.MOCK, properties = {
//     "spring.datasource.url=jdbc:h2:mem:members-tests;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
//     "spring.datasource.username=sa", "spring.datasource.password=",
//     "spring.jpa.hibernate.ddl-auto=create-drop", "spring.h2.console.enabled=false",
//     "app.jwt.secret=member-test-signing-key-that-is-at-least-32-bytes-long",
//     "app.storage.type=local", "app.storage.local-directory=target/test-uploads",
//     "app.storage.public-base-url=http://localhost:8080/uploads",
//     "spring.mail.host=localhost", "app.mail.from=reset@example.test",
//     "app.mail.reset-base-url=http://localhost:5173/reset-password"
// })
// @AutoConfigureMockMvc
// @ActiveProfiles("local")
// class MembersApiIntegrationTest {
//   @Autowired MockMvc mvc;
//   @Autowired ObjectMapper json;
//   @Autowired Repos.Users users;
//   @Autowired Repos.PasswordResetTokens resetTokens;
//   @Autowired Repos.Wallets wallets;
//   @Autowired Repos.Transactions transactions;
//   @Autowired Repos.Transfers transfers;
//   @Autowired Repos.BankAccounts bankAccounts;
//   @Autowired Repos.WithdrawalRequests withdrawalRequests;
//   @Autowired Repos.DynamicSections dynamicSections;
//   @Autowired Repos.AuditLogs auditLogs;
//   @Autowired JwtService jwt;
//   @Autowired PasswordEncoder encoder;
//   @MockBean JavaMailSender mailSender;

//   private AppUser admin;
//   private String adminToken;
//   private AppUser member;
//   private String memberToken;

//   @BeforeEach
//   void createAdminAndMember() {
//     admin = new AppUser();
//     admin.userId = "admin" + UUID.randomUUID().toString().replace("-", "").substring(0, 8);
//     admin.displayName = "Test Admin";
//     admin.passwordHash = encoder.encode("test-admin-password");
//     admin.role = "ADMIN";
//     admin.active = true;
//     users.save(admin);
//     adminToken = jwt.create(admin.userId, admin.role);

//     member = new AppUser();
//     member.userId = "member" + UUID.randomUUID().toString().replace("-", "").substring(0, 8);
//     member.displayName = "Test Member";
//     member.passwordHash = encoder.encode("test-member-password");
//     member.role = "USER";
//     member.active = true;
//     member.email = "member@example.com";
//     users.save(member);
//     memberToken = jwt.create(member.userId, member.role);
//   }

//   @Test
//   void adminCreatedPagesArePubliclyListedInOrderAndCanBeHiddenAndDeleted() throws Exception {
//     String body = json.writeValueAsString(Map.of(
//         "slug", "news-" + UUID.randomUUID().toString().substring(0, 8),
//         "title", "Member News", "body", "Published test page", "sortOrder", 0, "published", true));
//     JsonNode created = json.readTree(mvc.perform(post("/api/admin/pages")
//         .header("Authorization", "Bearer " + adminToken).contentType(MediaType.APPLICATION_JSON).content(body))
//         .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
//     long id = created.get("id").asLong();
//     String slug = created.get("slug").asText();

//     mvc.perform(get("/api/content/pages").header("Authorization", "Bearer " + adminToken))
//         .andExpect(status().isOk()).andExpect(jsonPath("$[0].slug").value(slug));

//     String hidden = json.writeValueAsString(Map.of(
//         "slug", slug, "title", "Member News", "body", "Published test page", "sortOrder", 0, "published", false));
//     mvc.perform(put("/api/admin/pages/{id}", id).header("Authorization", "Bearer " + adminToken)
//         .contentType(MediaType.APPLICATION_JSON).content(hidden)).andExpect(status().isOk());
//     mvc.perform(get("/api/content/pages").header("Authorization", "Bearer " + adminToken))
//         .andExpect(status().isOk()).andExpect(jsonPath("$[*].slug", org.hamcrest.Matchers.not(hasItem(slug))));

//     String published = hidden.replace("\"published\":false", "\"published\":true");
//     mvc.perform(put("/api/admin/pages/{id}", id).header("Authorization", "Bearer " + adminToken)
//         .contentType(MediaType.APPLICATION_JSON).content(published)).andExpect(status().isOk());
//     mvc.perform(get("/api/content/pages").header("Authorization", "Bearer " + adminToken))
//         .andExpect(status().isOk()).andExpect(jsonPath("$[0].slug").value(slug))
//         .andExpect(jsonPath("$[*].slug", hasItem(slug)));
//     mvc.perform(delete("/api/admin/pages/{id}", id).header("Authorization", "Bearer " + adminToken))
//         .andExpect(status().isOk());
//     mvc.perform(get("/api/content/pages").header("Authorization", "Bearer " + adminToken))
//         .andExpect(status().isOk()).andExpect(jsonPath("$[*].slug", org.hamcrest.Matchers.not(hasItem(slug))));

//     String reserved = json.writeValueAsString(Map.of(
//         "slug", "admin", "title", "Invalid", "body", "", "sortOrder", 1, "published", true));
//     mvc.perform(post("/api/admin/pages").header("Authorization", "Bearer " + adminToken)
//         .contentType(MediaType.APPLICATION_JSON).content(reserved)).andExpect(status().isBadRequest());
//   }

//   @Test
//   void memberDeactivationRevokesExistingJwtAndAdminCanChangeRoles() throws Exception {
//     AppUser member = createMember("member", null);
//     String memberToken = jwt.create(member.userId, member.role);

//     mvc.perform(patch("/api/admin/users/{id}/status", member.id).header("Authorization", "Bearer " + adminToken)
//         .contentType(MediaType.APPLICATION_JSON).content("{\"active\":false}"))
//         .andExpect(status().isOk());
//     mvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + memberToken))
//         .andExpect(status().isUnauthorized());

//     mvc.perform(patch("/api/admin/users/{id}/status", member.id).header("Authorization", "Bearer " + adminToken)
//         .contentType(MediaType.APPLICATION_JSON).content("{\"active\":true}"))
//         .andExpect(status().isOk());
//     mvc.perform(put("/api/admin/users/{id}/role", member.id).header("Authorization", "Bearer " + adminToken)
//         .contentType(MediaType.APPLICATION_JSON).content("{\"role\":\"ADMIN\"}"))
//         .andExpect(status().isOk());
//     mvc.perform(get("/api/admin/users").header("Authorization", "Bearer " + memberToken))
//         .andExpect(status().isOk());
//     mvc.perform(put("/api/admin/users/{id}/role", member.id).header("Authorization", "Bearer " + memberToken)
//         .contentType(MediaType.APPLICATION_JSON).content("{\"role\":\"USER\"}"))
//         .andExpect(status().isBadRequest());
//   }

//   @Test
//   void adminUploadsVerifiedImageAndResetEmailFlowUsesOneTimeToken() throws Exception {
//     var png = new ByteArrayOutputStream();
//     ImageIO.write(new BufferedImage(2, 2, BufferedImage.TYPE_INT_RGB), "png", png);
//     var file = new MockMultipartFile("file", "member.png", "image/png", png.toByteArray());
//     String imageUrl = mvc.perform(multipart("/api/admin/uploads").file(file).header("Authorization", "Bearer " + adminToken))
//         .andExpect(status().isOk()).andExpect(jsonPath("$.imageUrl").value(org.hamcrest.Matchers.containsString("/uploads/")))
//         .andReturn().getResponse().getContentAsString();
//     String imagePath = json.readTree(imageUrl).get("imageUrl").asText().replace("http://localhost:8080", "");
//     mvc.perform(get(imagePath)).andExpect(status().isOk()).andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.content().contentType("image/png"));

//     AppUser member = createMember("reset", "reset-" + UUID.randomUUID().toString().substring(0, 8) + "@example.test");
//     String generic = mvc.perform(post("/api/auth/forgot-password").contentType(MediaType.APPLICATION_JSON)
//         .content(json.writeValueAsString(Map.of("email", member.email))))
//         .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
//     var message = ArgumentCaptor.forClass(SimpleMailMessage.class);
//     verify(mailSender).send(message.capture());
//     String text = message.getValue().getText();
//     int tokenIndex = text.indexOf("#token=");
//     String rawToken = text.substring(tokenIndex + 7).split("\\s", 2)[0];
//     var storedToken = resetTokens.findAll().stream().filter(token -> token.userId.equals(member.userId)).findFirst().orElseThrow();
//     assertNotEquals(storedToken.tokenHash, rawToken);
//     org.junit.jupiter.api.Assertions.assertEquals(64, storedToken.tokenHash.length());

//     mvc.perform(post("/api/auth/reset-password").contentType(MediaType.APPLICATION_JSON)
//         .content(json.writeValueAsString(Map.of("token", rawToken, "newPassword", "new-test-password"))))
//         .andExpect(status().isOk());
//     mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
//         .content(json.writeValueAsString(Map.of("userId", member.userId, "password", "new-test-password"))))
//         .andExpect(status().isOk()).andExpect(jsonPath("$.token").isNotEmpty());
//     mvc.perform(post("/api/auth/reset-password").contentType(MediaType.APPLICATION_JSON)
//         .content(json.writeValueAsString(Map.of("token", rawToken, "newPassword", "another-test-password"))))
//         .andExpect(status().isBadRequest());

//     String unknownResponse = mvc.perform(post("/api/auth/forgot-password").contentType(MediaType.APPLICATION_JSON)
//         .content(json.writeValueAsString(Map.of("email", "unknown@example.test"))))
//         .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
//     org.junit.jupiter.api.Assertions.assertEquals(generic, unknownResponse);
//   }

//   @Test
//   void walletCreditDebitAndTransactionHistory() throws Exception {
//     // Admin credits member wallet
//     mvc.perform(post("/api/admin/wallets/adjust")
//         .header("Authorization", "Bearer " + adminToken)
//         .param("userId", member.userId)
//         .contentType(MediaType.APPLICATION_JSON)
//         .content(json.writeValueAsString(Map.of("amount", "5000.00", "description", "Welcome bonus"))))
//         .andExpect(status().isOk());

//     // Member checks wallet
//     String walletResp = mvc.perform(get("/api/wallet/me")
//         .header("Authorization", "Bearer " + memberToken))
//         .andExpect(status().isOk())
//         .andReturn().getResponse().getContentAsString();
//     JsonNode wallet = json.readTree(walletResp);
//     org.junit.jupiter.api.Assertions.assertEquals("5000.00", wallet.get("balance").asText());

//     // Member checks transactions
//     mvc.perform(get("/api/wallet/me/transactions")
//         .header("Authorization", "Bearer " + adminToken)) // admin can view
//         .andExpect(status().isOk())
//         .andExpect(jsonPath("$[0].type").value("CREDIT"))
//         .andExpect(jsonPath("$[0].amount").value(5000.00));

//     // Admin debits member wallet
//     mvc.perform(post("/api/admin/wallets/adjust")
//         .header("Authorization", "Bearer " + adminToken)
//         .param("userId", member.userId)
//         .contentType(MediaType.APPLICATION_JSON)
//         .content(json.writeValueAsString(Map.of("amount", "1000.00", "description", "Fee"))))
//         .andExpect(status().isOk());

//     // Verify balance updated
//     mvc.perform(get("/api/wallet/me")
//         .header("Authorization", "Bearer " + memberToken))
//         .andExpect(status().isOk())
//         .andExpect(jsonPath("$.balance").value(4000.00));
//   }

//   @Test
//   void transferBetweenUsers() throws Exception {
//     // Credit both wallets
//     mvc.perform(post("/api/admin/wallets/adjust")
//         .header("Authorization", "Bearer " + adminToken)
//         .param("userId", member.userId)
//         .contentType(MediaType.APPLICATION_JSON)
//         .content(json.writeValueAsString(Map.of("amount", "5000.00", "description", "Funding"))))
//         .andExpect(status().isOk());

//     AppUser member2 = createMember("member2", "member2@example.com");
//     mvc.perform(post("/api/admin/wallets/adjust")
//         .header("Authorization", "Bearer " + adminToken)
//         .param("userId", member2.userId)
//         .contentType(MediaType.APPLICATION_JSON)
//         .content(json.writeValueAsString(Map.of("amount", "2000.00", "description", "Funding"))))
//         .andExpect(status().isOk());

//     // Member initiates transfer
//     String transferResp = mvc.perform(post("/api/transfers")
//         .header("Authorization", "Bearer " + memberToken)
//         .contentType(MediaType.APPLICATION_JSON)
//         .content(json.writeValueAsString(Map.of("toUserId", member2.userId, "amount", "1000.00", "description", "Test transfer"))))
//         .andExpect(status().isOk())
//         .andReturn().getResponse().getContentAsString();
//     JsonNode transfer = json.readTree(transferResp);
//     Long transferId = transfer.get("id").asLong();

//     // Transfer should be pending
//     org.junit.jupiter.api.Assertions.assertEquals("PENDING", transfer.get("status").asText());

//     // Admin completes transfer
//     mvc.perform(post("/api/admin/transfers/{id}/complete", transferId)
//         .header("Authorization", "Bearer " + adminToken))
//         .andExpect(status().isOk())
//         .andExpect(jsonPath("$.status").value("COMPLETED"));

//     // Verify balances
//     mvc.perform(get("/api/wallet/me")
//         .header("Authorization", "Bearer " + memberToken))
//         .andExpect(status().isOk())
//         .andExpect(jsonPath("$.balance").value(4000.00));
//     mvc.perform(get("/api/wallet/me")
//         .header("Authorization", "Bearer " + jwt.create(member2.userId, member2.role)))
//         .andExpect(status().isOk())
//         .andExpect(jsonPath("$.balance").value(3000.00));

//     // Check transaction history
//     mvc.perform(get("/api/wallet/me/transactions")
//         .header("Authorization", "Bearer " + memberToken))
//         .andExpect(status().isOk())
//         .andExpect(jsonPath("$[?(@.type=='DEBIT' && @.amount==1000)].amount").exists());
//   }

//   @Test
//   void bankAccountLifecycle() throws Exception {
//     // Member creates bank account
//     String createResp = mvc.perform(post("/api/bank-accounts")
//         .header("Authorization", "Bearer " + memberToken)
//         .contentType(MediaType.APPLICATION_JSON)
//         .content(json.writeValueAsString(Map.of(
//             "accountHolderName", "Test Member",
//             "accountNumber", "1234567890",
//             "ifscCode", "BANK0001234",
//             "bankName", "Test Bank",
//             "branchName", "Main Branch"
//         ))))
//         .andExpect(status().isOk())
//         .andReturn().getResponse().getContentAsString();
//     JsonNode account = json.readTree(createResp);
//     Long accountId = account.get("id").asLong();

//     // Should be pending
//     org.junit.jupiter.api.Assertions.assertEquals("PENDING", account.get("status").asText());

//     // Member can see their accounts
//     mvc.perform(get("/api/bank-accounts")
//         .header("Authorization", "Bearer " + memberToken))
//         .andExpect(status().isOk())
//         .andExpect(jsonPath("$[0].id").value(accountId));

//     // Admin approves
//     mvc.perform(post("/api/admin/bank-accounts/{id}/approve", accountId)
//         .header("Authorization", "Bearer " + adminToken))
//         .andExpect(status().isOk())
//         .andExpect(jsonPath("$.status").value("APPROVED"));

//     // Member can see approved account
//     mvc.perform(get("/api/bank-accounts/approved")
//         .header("Authorization", "Bearer " + memberToken))
//         .andExpect(status().isOk())
//         .andExpect(jsonPath("$.id").value(accountId));

//     // Admin can block
//     mvc.perform(post("/api/admin/bank-accounts/{id}/block", accountId)
//         .header("Authorization", "Bearer " + adminToken))
//         .andExpect(status().isOk())
//         .andExpect(jsonPath("$.status").value("BLOCKED"));
//   }

//   @Test
//   void withdrawalRequestLifecycle() throws Exception {
//     // Credit wallet
//     mvc.perform(post("/api/admin/wallets/adjust")
//         .header("Authorization", "Bearer " + adminToken)
//         .param("userId", member.userId)
//         .contentType(MediaType.APPLICATION_JSON)
//         .content(json.writeValueAsString(Map.of("amount", "10000.00", "description", "Funding"))))
//         .andExpect(status().isOk());

//     // Create approved bank account
//     String bankResp = mvc.perform(post("/api/bank-accounts")
//         .header("Authorization", "Bearer " + memberToken)
//         .contentType(MediaType.APPLICATION_JSON)
//         .content(json.writeValueAsString(Map.of(
//             "accountHolderName", "Test Member",
//             "accountNumber", "1234567890",
//             "ifscCode", "BANK0001234",
//             "bankName", "Test Bank",
//             "branchName", "Main Branch"
//         ))))
//         .andExpect(status().isOk())
//         .andReturn().getResponse().getContentAsString();
//     JsonNode bankAccount = json.readTree(bankResp);
//     Long bankAccountId = bankAccount.get("id").asLong();

//     // Approve bank account
//     mvc.perform(post("/api/admin/bank-accounts/{id}/approve", bankAccountId)
//         .header("Authorization", "Bearer " + adminToken))
//         .andExpect(status().isOk());

//     // Member creates withdrawal request
//     String withdrawResp = mvc.perform(post("/api/withdrawals")
//         .header("Authorization", "Bearer " + memberToken)
//         .contentType(MediaType.APPLICATION_JSON)
//         .content(json.writeValueAsString(Map.of("amount", "5000.00", "bankAccountId", bankAccountId))))
//         .andExpect(status().isOk())
//         .andReturn().getResponse().getContentAsString();
//     JsonNode withdrawal = json.readTree(withdrawResp);
//     Long withdrawalId = withdrawal.get("id").asLong();

//     // Should be pending
//     org.junit.jupiter.api.Assertions.assertEquals("PENDING", withdrawal.get("status").asText());

//     // Admin approves
//     mvc.perform(post("/api/admin/withdrawals/{id}/approve", withdrawalId)
//         .header("Authorization", "Bearer " + adminToken)
//         .contentType(MediaType.APPLICATION_JSON)
//         .content(json.writeValueAsString(Map.of("adminNotes", "Approved"))))
//         .andExpect(status().isOk())
//         .andExpect(jsonPath("$.status").value("APPROVED"));

//     // Wallet balance should be debited
//     mvc.perform(get("/api/wallet/me")
//         .header("Authorization", "Bearer " + memberToken))
//         .andExpect(status().isOk())
//         .andExpect(jsonPath("$.balance").value(5000.00));

//     // Admin marks paid
//     mvc.perform(post("/api/admin/withdrawals/{id}/paid", withdrawalId)
//         .header("Authorization", "Bearer " + adminToken))
//         .andExpect(status().isOk())
//         .andExpect(jsonPath("$.status").value("PAID"));
//   }

//   @Test
//   void dynamicSectionsCrudAndReorder() throws Exception {
//     // Create section
//     String createResp = mvc.perform(post("/api/admin/sections")
//         .header("Authorization", "Bearer " + adminToken)
//         .contentType(MediaType.APPLICATION_JSON)
//         .content(json.writeValueAsString(Map.of(
//             "title", "Test Section",
//             "description", "Test description",
//             "content", "Test content",
//             "type", "CONTENT",
//             "sortOrder", 0,
//             "published", true
//         ))))
//         .andExpect(status().isOk())
//         .andReturn().getResponse().getContentAsString();
//     JsonNode section = json.readTree(createResp);
//     Long sectionId = section.get("id").asLong();

//     // List sections
//     mvc.perform(get("/api/admin/sections")
//         .header("Authorization", "Bearer " + adminToken))
//         .andExpect(status().isOk())
//         .andExpect(jsonPath("$[0].id").value(sectionId));

//     // Update section
//     mvc.perform(put("/api/admin/sections/{id}", sectionId)
//         .header("Authorization", "Bearer " + adminToken)
//         .contentType(MediaType.APPLICATION_JSON)
//         .content(json.writeValueAsString(Map.of(
//             "title", "Updated Section",
//             "description", "Updated description",
//             "content", "Updated content",
//             "type", "CONTENT",
//             "sortOrder", 0,
//             "published", true
//         ))))
//         .andExpect(status().isOk())
//         .andExpect(jsonPath("$.title").value("Updated Section"));

//     // Create another section
//     String createResp2 = mvc.perform(post("/api/admin/sections")
//         .header("Authorization", "Bearer " + adminToken)
//         .contentType(MediaType.APPLICATION_JSON)
//         .content(json.writeValueAsString(Map.of(
//             "title", "Second Section",
//             "type", "CONTENT",
//             "published", true
//         ))))
//         .andExpect(status().isOk())
//         .andReturn().getResponse().getContentAsString();
//     JsonNode section2 = json.readTree(createResp2);
//     Long sectionId2 = section2.get("id").asLong();

//     // Reorder sections
//     mvc.perform(post("/api/admin/sections/reorder")
//         .header("Authorization", "Bearer " + adminToken)
//         .contentType(MediaType.APPLICATION_JSON)
//         .content(json.writeValueAsString(Map.of("items", List.of(
//             Map.of("id", sectionId2, "sortOrder", 0),
//             Map.of("id", sectionId, "sortOrder", 1)
//         )))))
//         .andExpect(status().isOk())
//         .andExpect(jsonPath("$[0].id").value(sectionId2))
//         .andExpect(jsonPath("$[1].id").value(sectionId));

//     // Delete section
//     mvc.perform(delete("/api/admin/sections/{id}", sectionId)
//         .header("Authorization", "Bearer " + adminToken))
//         .andExpect(status().isOk());

//     // Verify deleted
//     mvc.perform(get("/api/admin/sections")
//         .header("Authorization", "Bearer " + adminToken))
//         .andExpect(status().isOk())
//         .andExpect(jsonPath("$[*].id", org.hamcrest.Matchers.not(hasItem(sectionId))));
//   }

//   @Test
//   void auditLogsRecordActions() throws Exception {
//     // Perform an action that should be audited
//     mvc.perform(post("/api/admin/wallets/adjust")
//         .header("Authorization", "Bearer " + adminToken)
//         .param("userId", member.userId)
//         .contentType(MediaType.APPLICATION_JSON)
//         .content(json.writeValueAsString(Map.of("amount", "100.00", "description", "Test"))))
//         .andExpect(status().isOk());

//     // Check audit logs
//     mvc.perform(get("/api/admin/audit-logs")
//         .header("Authorization", "Bearer " + adminToken)
//         .param("action", "WALLET_CREDIT"))
//         .andExpect(status().isOk())
//         .andExpect(jsonPath("$[0].action").value("WALLET_CREDIT"))
//         .andExpect(jsonPath("$[0].userId").value(admin.userId));
//   }

//   private AppUser createMember(String prefix, String email) {
//     AppUser member = new AppUser();
//     member.userId = prefix + UUID.randomUUID().toString().replace("-", "").substring(0, 8);
//     member.displayName = prefix;
//     member.email = email;
//     member.passwordHash = encoder.encode("old-member-password");
//     member.role = "USER";
//     member.active = true;
//     return users.save(member);
//   }
// }