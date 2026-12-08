package com.members.app;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.UUID;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "app.storage.type", havingValue = "local")
public class LocalImageStorage implements ImageStorage {
  private final Path directory;
  private final String publicBaseUrl;

  public LocalImageStorage(@Value("${app.storage.local-directory:./uploads}") String directory,
                           @Value("${app.storage.public-base-url:http://localhost:8080/uploads}") String publicBaseUrl) {
    this.directory = Path.of(directory).toAbsolutePath().normalize();
    this.publicBaseUrl = stripTrailingSlash(publicBaseUrl);
  }

  @Override
  public String save(ImageValidator.ImageData image) {
    String filename = UUID.randomUUID() + "." + image.extension();
    Path target = directory.resolve(filename).normalize();
    if (!target.getParent().equals(directory)) throw new IllegalStateException("Invalid generated image path");
    try {
      Files.createDirectories(directory);
      Files.write(target, image.bytes(), StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE);
      return publicBaseUrl + "/" + filename;
    } catch (IOException ex) {
      throw new IllegalStateException("Could not store uploaded image", ex);
    }
  }

  Path directory() { return directory; }

  private static String stripTrailingSlash(String value) {
    return value.endsWith("/") ? value.substring(0, value.length() - 1) : value;
  }
}
