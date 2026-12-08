package com.members.app;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.Iterator;
import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

@Component
public class ImageValidator {
  private static final long MAX_BYTES = 5L * 1024 * 1024;
  private static final int MAX_DIMENSION = 6000;
  private static final long MAX_PIXELS = 30_000_000L;

  public record ImageData(byte[] bytes, String extension, String contentType) {}

  public ImageData validate(MultipartFile file) {
    if (file == null || file.isEmpty())
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Choose an image to upload");
    if (file.getSize() > MAX_BYTES)
      throw new ResponseStatusException(HttpStatus.PAYLOAD_TOO_LARGE, "Images must be 5 MB or smaller");
    try {
      byte[] bytes = file.getBytes();
      try (ImageInputStream input = ImageIO.createImageInputStream(new ByteArrayInputStream(bytes))) {
        if (input == null) throw invalid();
        Iterator<ImageReader> readers = ImageIO.getImageReaders(input);
        if (!readers.hasNext()) throw invalid();
        ImageReader reader = readers.next();
        try {
          reader.setInput(input, true, true);
          String format = reader.getFormatName().toLowerCase(java.util.Locale.ROOT);
          String extension = switch (format) {
            case "png" -> "png";
            case "jpeg", "jpg" -> "jpg";
            case "gif" -> "gif";
            default -> throw invalid();
          };
          int width = reader.getWidth(0);
          int height = reader.getHeight(0);
          if (width < 1 || height < 1 || width > MAX_DIMENSION || height > MAX_DIMENSION
              || (long) width * height > MAX_PIXELS) throw invalid();
          BufferedImage decoded = reader.read(0);
          if (decoded == null) throw invalid();
          String contentType = switch (extension) {
            case "png" -> "image/png";
            case "jpg" -> "image/jpeg";
            default -> "image/gif";
          };
          return new ImageData(bytes, extension, contentType);
        } finally { reader.dispose(); }
      }
    } catch (ResponseStatusException ex) {
      throw ex;
    } catch (IOException ex) {
      throw invalid();
    }
  }

  private static ResponseStatusException invalid() {
    return new ResponseStatusException(HttpStatus.BAD_REQUEST, "Only valid PNG, JPEG, or GIF images are allowed");
  }
}
