package in.shopsphere.controller;

import static in.shopsphere.exception.Problem.check;

import in.shopsphere.exception.Problem;
import java.io.*;
import java.nio.file.*;
import java.util.*;
import javax.imageio.ImageIO;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;

@RestController
public class Images {
  @Value("${app.bucket}")
  String bucket;

  @Value("${AWS_REGION:ap-south-1}")
  String region;

  private final Path root = Path.of("uploads");

  @PostMapping(value = "/api/admin/images", consumes = "multipart/form-data")
  public Map<String, String> upload(@RequestParam MultipartFile file) throws IOException {
    byte[] bytes = sanitize(file);
    String key = UUID.randomUUID() + ".png";
    if (bucket.isBlank()) {
      Files.createDirectories(root);
      Files.write(root.resolve(key), bytes, StandardOpenOption.CREATE_NEW);
      return Map.of("url", "/uploads/" + key);
    }
    try (var s3 = S3Client.builder().region(Region.of(region)).build()) {
      s3.putObject(
          b -> b.bucket(bucket).key("products/" + key).contentType("image/png"),
          RequestBody.fromBytes(bytes));
      return Map.of("url", "/uploads/" + key);
    }
  }

  private byte[] sanitize(MultipartFile file) {
    try (var input = ImageIO.createImageInputStream(file.getInputStream());
        var out = new ByteArrayOutputStream()) {
      var readers = ImageIO.getImageReaders(input);
      check(readers.hasNext(), "Choose a JPEG or PNG image.");
      var reader = readers.next();
      try {
        reader.setInput(input);
        check(
            Set.of("JPEG", "PNG").contains(reader.getFormatName().toUpperCase(Locale.ROOT))
                && reader.getWidth(0) <= 3000
                && reader.getHeight(0) <= 3000,
            "Use JPEG or PNG up to 3000 × 3000.");
        ImageIO.write(reader.read(0), "png", out);
        return out.toByteArray();
      } finally {
        reader.dispose();
      }
    } catch (IOException e) {
      throw new Problem("Invalid image.");
    }
  }

  @GetMapping(value = "/uploads/{name}", produces = "image/png")
  public byte[] image(@PathVariable String name) throws IOException {
    if (!name.matches("[a-f0-9-]{36}[.]png")) throw new Problem(404, "Image missing.");
    if (!bucket.isBlank()) {
      try (var s3 = S3Client.builder().region(Region.of(region)).build()) {
        return s3.getObjectAsBytes(b -> b.bucket(bucket).key("products/" + name)).asByteArray();
      } catch (software.amazon.awssdk.services.s3.model.NoSuchKeyException e) {
        throw new Problem(404, "Image missing.");
      }
    }
    if (!Files.isRegularFile(root.resolve(name))) throw new Problem(404, "Image missing.");
    return Files.readAllBytes(root.resolve(name));
  }
}
