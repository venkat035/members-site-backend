package com.members.app;

import java.util.Map;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/admin/uploads")
public class ImageUploadController {
  private final ImageStorage storage;
  private final ImageValidator validator;

  public ImageUploadController(ImageStorage storage, ImageValidator validator) {
    this.storage = storage; this.validator = validator;
  }

  @PostMapping
  public Map<String, String> upload(@RequestPart("file") MultipartFile file) {
    return Map.of("imageUrl", storage.save(validator.validate(file)));
  }
}
