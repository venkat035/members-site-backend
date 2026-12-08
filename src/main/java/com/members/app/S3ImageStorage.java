package com.members.app;

import java.net.URI;
import java.util.UUID;
import jakarta.annotation.PreDestroy;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.DefaultCredentialsProvider;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.S3Configuration;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.core.sync.RequestBody;

@Component
@ConditionalOnProperty(name = "app.storage.type", havingValue = "s3")
public class S3ImageStorage implements ImageStorage {
  private final S3Client s3;
  private final String bucket;
  private final String publicBaseUrl;

  public S3ImageStorage(@Value("${app.storage.s3.region}") String region,
                        @Value("${app.storage.s3.bucket}") String bucket,
                        @Value("${app.storage.s3.public-base-url}") String publicBaseUrl,
                        @Value("${app.storage.s3.endpoint:}") String endpoint,
                        @Value("${app.storage.s3.access-key:}") String accessKey,
                        @Value("${app.storage.s3.secret-key:}") String secretKey) {
    if (region.isBlank() || bucket.isBlank() || publicBaseUrl.isBlank())
      throw new IllegalStateException("S3 storage requires region, bucket, and public base URL configuration");
    URI publicUri = URI.create(publicBaseUrl);
    if (!"https".equalsIgnoreCase(publicUri.getScheme()) || publicUri.getHost() == null)
      throw new IllegalStateException("S3 public base URL must use HTTPS");
    this.bucket = bucket;
    this.publicBaseUrl = stripTrailingSlash(publicBaseUrl);
    var builder = S3Client.builder().region(Region.of(region));
    if (!endpoint.isBlank()) {
      builder.endpointOverride(URI.create(endpoint))
          .serviceConfiguration(S3Configuration.builder().pathStyleAccessEnabled(true).build());
    }
    if (!accessKey.isBlank() && !secretKey.isBlank()) {
      builder.credentialsProvider(StaticCredentialsProvider.create(AwsBasicCredentials.create(accessKey, secretKey)));
    } else {
      builder.credentialsProvider(DefaultCredentialsProvider.create());
    }
    this.s3 = builder.build();
  }

  @Override
  public String save(ImageValidator.ImageData image) {
    String key = "member-site/" + UUID.randomUUID() + "." + image.extension();
    s3.putObject(PutObjectRequest.builder().bucket(bucket).key(key).contentType(image.contentType()).build(),
        RequestBody.fromBytes(image.bytes()));
    return publicBaseUrl + "/" + key;
  }

  @PreDestroy
  void close() { s3.close(); }

  private static String stripTrailingSlash(String value) {
    return value.endsWith("/") ? value.substring(0, value.length() - 1) : value;
  }
}
