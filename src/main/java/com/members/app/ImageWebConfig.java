package com.members.app;

import java.nio.file.Path;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
@ConditionalOnProperty(name = "app.storage.type", havingValue = "local")
public class ImageWebConfig implements WebMvcConfigurer {
  private final String location;

  public ImageWebConfig(@Value("${app.storage.local-directory:./uploads}") String directory) {
    String uri = Path.of(directory).toAbsolutePath().normalize().toUri().toString();
    this.location = uri.endsWith("/") ? uri : uri + "/";
  }

  @Override
  public void addResourceHandlers(ResourceHandlerRegistry registry) {
    registry.addResourceHandler("/uploads/**").addResourceLocations(location);
  }
}
