package com.members.app;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.boot.autoconfigure.security.servlet.UserDetailsServiceAutoConfiguration;
import com.members.app.Models.Page;
import com.members.app.Models.SiteSetting;
import com.members.app.Models.DynamicSection;

@SpringBootApplication(exclude = UserDetailsServiceAutoConfiguration.class)
@EnableJpaRepositories(basePackageClasses = Repos.class, considerNestedRepositories = true)
public class Application {
  private static final String INFO_PAGE_TEXT = "This section is informational content only.";
  public static void main(String[] args) { SpringApplication.run(Application.class, args); }

  /** Creates the single admin account on first start if ADMIN_USER / ADMIN_PASSWORD are set. */
  @Bean
  CommandLineRunner bootstrapAdmin(Repos.Users users, PasswordEncoder enc,
                                   @Value("${app.admin.user:}") String user,
                                   @Value("${app.admin.password:}") String password) {
    return args -> {
      if (!user.isBlank() && password.length() >= 8 && !users.existsByRole("ADMIN")) {
        var a = new Models.AppUser();
        a.userId = user; a.role = "ADMIN"; a.displayName = "Admin";
        a.passwordHash = enc.encode(password);
        users.save(a);
      }
    };
  }

  /** Seed the file-backed local H2 database only; PostgreSQL starter data comes from db/schema.sql. */
  @Bean
  @Profile("local")
  CommandLineRunner bootstrapLocalContent(Repos.Settings settings, Repos.Pages pages, Repos.DynamicSections sections) {
    return args -> {
      if (settings.count() == 0) {
        settings.saveAll(java.util.List.of(
            new SiteSetting("site_title", "Krest Victory"),
            new SiteSetting("tagline", "Building Dreams · Building Future"),
            new SiteSetting("logo_url", ""),
            new SiteSetting("thank_you_text", "Thank you for being part of our community."),
            new SiteSetting("contact_text", "Add your contact details here.")));
      }
      if (pages.count() == 0) {
        pages.saveAll(java.util.List.of(
            localPage("home", "Welcome", "Welcome to the Krest Victory members community.", 1),
            localPage("packages", "Packages", "Add package information in Admin.", 2),
            localPage("referral", "Referral Income", INFO_PAGE_TEXT, 3),
            localPage("leader", "Level Income", INFO_PAGE_TEXT, 4),
            localPage("bonanza", "Bonanza", INFO_PAGE_TEXT, 5),
            localPage("about", "About & Contact", "Add your about information and rules here.", 6)));
      }
      if (sections.count() == 0) {
        sections.saveAll(java.util.List.of(
            localSection("Hero Banner", "Main hero section with company branding", "Welcome to Krest Victory", DynamicSection.SectionType.HERO_BANNER, 1, true),
            localSection("Company Introduction", "About our company and mission", "We are building dreams and future together.", DynamicSection.SectionType.COMPANY_INTRO, 2, true),
            localSection("Packages", "Investment packages offered", "Explore our range of packages designed for your growth.", DynamicSection.SectionType.PACKAGES, 3, true),
            localSection("Referral Information", "Details about referral income program", "Earn by referring others to join our community.", DynamicSection.SectionType.REFERRAL_INFO, 4, true),
            localSection("Level Income Information", "Details about level-based income", "Grow your income through our multi-level structure.", DynamicSection.SectionType.LEVEL_INCOME, 5, true),
            localSection("Bonanza Information", "Special bonanza offers and rewards", "Exciting bonanza rewards for active members.", DynamicSection.SectionType.BONANZA_INFO, 6, true),
            localSection("Success Stories", "Member success stories and testimonials", "Read inspiring stories from our community members.", DynamicSection.SectionType.SUCCESS_STORIES, 7, true),
            localSection("Announcements", "Latest news and updates", "Stay updated with our latest announcements.", DynamicSection.SectionType.ANNOUNCEMENTS, 8, true),
            localSection("Contact Information", "Get in touch with us", "Contact us for any queries or support.", DynamicSection.SectionType.CONTACT_INFO, 9, true),
            localSection("Footer", "Footer content and links", "© 2026 Krest Victory. All rights reserved.", DynamicSection.SectionType.FOOTER, 10, true)));
      }
    };
  }

  private static Page localPage(String slug, String title, String body, int order) {
    var page = new Page();
    page.slug = slug; page.title = title; page.body = body; page.sortOrder = order;
    return page;
  }

  private static DynamicSection localSection(String title, String description, String content, DynamicSection.SectionType type, int order, boolean isSystem) {
    var section = new DynamicSection();
    section.title = title;
    section.description = description;
    section.content = content;
    section.type = type;
    section.sortOrder = order;
    section.isSystem = isSystem;
    section.published = true;
    return section;
  }
}