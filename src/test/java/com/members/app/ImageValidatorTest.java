package com.members.app;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.server.ResponseStatusException;

class ImageValidatorTest {
  private final ImageValidator validator = new ImageValidator();

  @Test
  void acceptsRealPngAndDerivesItsTypeFromTheImageContent() throws Exception {
    var bytes = new ByteArrayOutputStream();
    ImageIO.write(new BufferedImage(2, 2, BufferedImage.TYPE_INT_RGB), "png", bytes);
    var file = new MockMultipartFile("file", "spoof.jpg", "image/jpeg", bytes.toByteArray());

    var result = validator.validate(file);

    assertEquals("png", result.extension());
    assertEquals("image/png", result.contentType());
  }

  @Test
  void rejectsNonImageBytesEvenWhenTheFilenameLooksLikeAnImage() {
    var file = new MockMultipartFile("file", "image.png", "image/png", "not an image".getBytes());
    assertThrows(ResponseStatusException.class, () -> validator.validate(file));
  }
}
