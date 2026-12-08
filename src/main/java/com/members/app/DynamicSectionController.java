package com.members.app;

import com.members.app.Models.DynamicSection;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/sections")
public class DynamicSectionController {
  private final DynamicSectionService sectionService;

  public DynamicSectionController(DynamicSectionService sectionService) { this.sectionService = sectionService; }

  record CreateRequest(
    @NotBlank @Size(max = 160) String title,
    @Size(max = 1000) String description,
    @Size(max = 5000) String content,
    @Size(max = 500) String imageUrl,
    @Size(max = 500) String bannerUrl,
    @NotNull DynamicSection.SectionType type,
    int sortOrder,
    boolean published
  ) {}

  record UpdateRequest(
    @NotBlank @Size(max = 160) String title,
    @Size(max = 1000) String description,
    @Size(max = 5000) String content,
    @Size(max = 500) String imageUrl,
    @Size(max = 500) String bannerUrl,
    @NotNull DynamicSection.SectionType type,
    int sortOrder,
    boolean published
  ) {}

  record ReorderRequest(List<DynamicSectionService.ReorderItem> items) {}

  @GetMapping({ "", "/published" })
  public List<DynamicSection> getPublishedSections() {
    return sectionService.getPublishedSections();
  }

  @GetMapping("/admin/all")
  public List<DynamicSection> getAllSections() {
    return sectionService.getAllSections();
  }

  @GetMapping("/admin/type/{type}")
  public List<DynamicSection> getSectionsByType(@PathVariable DynamicSection.SectionType type) {
    return sectionService.getSectionsByType(type);
  }

  @PostMapping("/admin")
  public DynamicSection create(@Valid @RequestBody CreateRequest req, Authentication auth, HttpServletRequest request) {
    var section = new DynamicSection();
    section.title = req.title();
    section.description = req.description();
    section.content = req.content();
    section.imageUrl = req.imageUrl();
    section.bannerUrl = req.bannerUrl();
    section.type = req.type();
    section.sortOrder = req.sortOrder();
    section.published = req.published();
    section.isSystem = false;
    return sectionService.create(section, auth.getName(), request.getRemoteAddr());
  }

  @PutMapping("/admin/{id}")
  public DynamicSection update(@PathVariable Long id, @Valid @RequestBody UpdateRequest req, Authentication auth, HttpServletRequest request) {
    var section = new DynamicSection();
    section.title = req.title();
    section.description = req.description();
    section.content = req.content();
    section.imageUrl = req.imageUrl();
    section.bannerUrl = req.bannerUrl();
    section.type = req.type();
    section.sortOrder = req.sortOrder();
    section.published = req.published();
    return sectionService.update(id, section, auth.getName(), request.getRemoteAddr());
  }

  @DeleteMapping("/admin/{id}")
  public Map<String, String> delete(@PathVariable Long id, Authentication auth, HttpServletRequest request) {
    sectionService.delete(id, auth.getName(), request.getRemoteAddr());
    return Map.of("status", "ok");
  }

  @PostMapping("/admin/reorder")
  public List<DynamicSection> reorder(@Valid @RequestBody ReorderRequest req, Authentication auth, HttpServletRequest request) {
    return sectionService.reorder(req.items(), auth.getName(), request.getRemoteAddr());
  }
}