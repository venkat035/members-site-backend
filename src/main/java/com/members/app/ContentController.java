package com.members.app;

import com.members.app.Models.*;
import java.util.*;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
public class ContentController {
  private final Repos.Pages pages;
  private final Repos.Packages packages;
  private final Repos.Posts posts;
  private final Repos.Settings settings;

  public ContentController(Repos.Pages pages, Repos.Packages packages, Repos.Posts posts, Repos.Settings settings) {
    this.pages = pages; this.packages = packages; this.posts = posts; this.settings = settings;
  }

  static Map<String, String> asMap(List<SiteSetting> list) {
    Map<String, String> m = new LinkedHashMap<>();
    list.forEach(s -> m.put(s.name, s.val));
    return m;
  }

  /** Logo, title and tagline are shown on the login screen, so this one is public. */
  @GetMapping("/public/settings")
  public Map<String, String> publicSettings() { return asMap(settings.findAll()); }

  @GetMapping("/content/pages")
  public List<Page> pages() { return pages.findByPublishedTrueOrderBySortOrderAsc(); }

  @GetMapping("/content/packages")
  public List<PackageItem> packages() { return packages.findByActiveTrueOrderBySortOrderAsc(); }

  @GetMapping("/content/posts")
  public List<Post> posts() { return posts.findByPublishedTrueOrderByCreatedAtDesc(); }
}
