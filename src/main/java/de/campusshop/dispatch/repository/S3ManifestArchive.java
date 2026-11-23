package de.campusshop.dispatch.repository;

import de.campusshop.dispatch.config.DispatchProperties;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Repository;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;

import java.util.Optional;

/**
 * S3 implementation of {@link ManifestArchive}. The bucket is pre-created by the environment; never
 * create it here.
 *
 * <p>TODO (student): implement the three methods with the injected {@link S3Client} — see CW2 spec §4.1.
 */
@Repository
@Profile("!inmemory")
public class S3ManifestArchive implements ManifestArchive {

    private final S3Client s3;
    private final String bucket;

    public S3ManifestArchive(S3Client s3, DispatchProperties properties) {
        this.s3 = s3;
        this.bucket = properties.archive().bucket();
    }

    /** PutObject: the exact bytes, content type application/json. */
    @Override
    public void archive(String manifestKey, byte[] manifest) {
        PutObjectRequest request = PutObjectRequest.builder()
                .bucket(bucket)
                .key(manifestKey)
                .contentType("application/json")
                .build();
        s3.putObject(request, RequestBody.fromBytes(manifest));
    }

    /** GetObject: the stored bytes, or empty when the key does not exist. */
    @Override
    public Optional<byte[]> fetch(String manifestKey) {
        // TODO: implement
        throw new UnsupportedOperationException("TODO: implement S3ManifestArchive.fetch");
    }

    /** DeleteObject. */
    @Override
    public void remove(String manifestKey) {
        // TODO: implement
        throw new UnsupportedOperationException("TODO: implement S3ManifestArchive.remove");
    }
}