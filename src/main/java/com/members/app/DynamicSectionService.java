package com.members.app;

import com.members.app.Models.DynamicSection;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.transaction.Transactional;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;

@Service
public class DynamicSectionService {
  private final Repos.DynamicSections sections;
  private final AuditService auditService;

  public DynamicSectionService(Repos.DynamicSections sections, AuditService auditService) {
    this.sections = sections; this.auditService = auditService;
  }

  public List<DynamicSection> getPublishedSections() {
    return sections.findByPublishedTrueOrderBySortOrderAsc();
  }

  public List<DynamicSection> getAllSections() {
    return sections.findAllByOrderBySortOrderAsc();
  }

  public List<DynamicSection> getSectionsByType(DynamicSection.SectionType type) {
    return sections.findByTypeOrderBySortOrderAsc(type);
  }

  public Optional<DynamicSection> getSection(Long id) {
    return sections.findById(id);
  }

  @Transactional
  public DynamicSection create(DynamicSection section, String actorId, String ipAddress) {
    if (section.sortOrder == 0) {
      long maxOrder = sections.findAllByOrderBySortOrderAsc().stream().mapToInt(s -> s.sortOrder).max().orElse(0);
      section.sortOrder = (int) maxOrder + 1;
    }
    section.createdAt = java.time.Instant.now();
    section.updatedAt = java.time.Instant.now();
    var saved = sections.save(section);

    auditService.log(actorId, "SECTION_CREATED", "dynamic_section", saved.id, null,
        java.util.Map.of("title", saved.title, "type", saved.type.toString(), "sortOrder", saved.sortOrder), ipAddress);
    return saved;
  }

  @Transactional
  public DynamicSection update(Long id, DynamicSection input, String actorId, String ipAddress) {
    var existing = sections.findById(id).orElseThrow(() -> new IllegalArgumentException("Section not found"));

    var oldValues = java.util.Map.of("title", existing.title, "description", existing.description,
        "content", existing.content, "imageUrl", existing.imageUrl, "bannerUrl", existing.bannerUrl,
        "type", existing.type.toString(), "sortOrder", existing.sortOrder, "published", existing.published);

    existing.title = input.title;
    existing.description = input.description;
    existing.content = input.content;
    existing.imageUrl = input.imageUrl;
    existing.bannerUrl = input.bannerUrl;
    existing.type = input.type;
    existing.sortOrder = input.sortOrder;
    existing.published = input.published;
    existing.updatedAt = java.time.Instant.now();
    var saved = sections.save(existing);

    var newValues = java.util.Map.of("title", saved.title, "description", saved.description,
        "content", saved.content, "imageUrl", saved.imageUrl, "bannerUrl", saved.bannerUrl,
        "type", saved.type.toString(), "sortOrder", saved.sortOrder, "published", saved.published);
    auditService.log(actorId, "SECTION_UPDATED", "dynamic_section", saved.id, oldValues, newValues, ipAddress);
    return saved;
  }

  @Transactional
  public void delete(Long id, String actorId, String ipAddress) {
    var existing = sections.findById(id).orElseThrow(() -> new IllegalArgumentException("Section not found"));
    if (existing.isSystem) throw new IllegalArgumentException("Cannot delete system section");
    sections.deleteById(id);
    auditService.log(actorId, "SECTION_DELETED", "dynamic_section", id,
        java.util.Map.of("title", existing.title, "type", existing.type.toString()), ipAddress);
  }

  @Transactional
  public List<DynamicSection> reorder(List<ReorderItem> items, String actorId, String ipAddress) {
    for (var item : items) {
      var section = sections.findById(item.id()).orElseThrow(() -> new IllegalArgumentException("Section not found: " + item.id()));
      section.sortOrder = item.sortOrder();
      section.updatedAt = java.time.Instant.now();
      sections.save(section);
    }
    auditService.log(actorId, "SECTIONS_REORDERED", "dynamic_section", null,
        java.util.Map.of("count", items.size()), ipAddress);
    return sections.findAllByOrderBySortOrderAsc();
  }

  public record ReorderItem(Long id, int sortOrder) {}
}