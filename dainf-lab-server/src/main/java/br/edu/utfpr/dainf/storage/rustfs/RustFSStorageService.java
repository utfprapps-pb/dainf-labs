package br.edu.utfpr.dainf.storage.rustfs;

import br.edu.utfpr.dainf.exception.StorageException;
import br.edu.utfpr.dainf.storage.StorageKeys;
import br.edu.utfpr.dainf.storage.StorageObjectNotFoundException;
import br.edu.utfpr.dainf.storage.StorageService;
import br.edu.utfpr.dainf.storage.StoredObject;
import io.minio.*;
import io.minio.errors.ErrorResponseException;
import org.jboss.logging.Logger;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.InputStream;
import java.util.Set;

/**
 * Storage no RustFS (S3-compatível). A API acessa o RustFS pela rede docker
 * interna; o bucket continua privado e sem acesso direto do navegador.
 * O cliente é o SDK S3 {@code io.minio} (ver {@link RustFSConfig}).
 */
@Service
public class RustFSStorageService implements StorageService {

    private static final Logger LOGGER = Logger.getLogger(RustFSStorageService.class);
    private static final Set<String> NOT_FOUND_CODES = Set.of("NoSuchKey", "NoSuchObject", "NotFound");
    private static final long PART_SIZE = 10L * 1024 * 1024;

    private final MinioClient rustfsClient;
    private final String rootBucket;

    public RustFSStorageService(MinioClient rustfsClient, @Value("${storage.bucket}") String rootBucket) {
        this.rustfsClient = rustfsClient;
        this.rootBucket = rootBucket;
        checkBucket(rootBucket);
    }

    @Override
    public StoredObject get(String folder, String objectName) {
        String key = StorageKeys.resolve(folder, objectName);
        try {
            GetObjectResponse response = rustfsClient.getObject(GetObjectArgs.builder()
                    .bucket(rootBucket)
                    .object(key)
                    .build());
            String contentType = response.headers().get("Content-Type");
            String length = response.headers().get("Content-Length");
            long size = length == null ? -1 : Long.parseLong(length);
            return new StoredObject(response, contentType, size);
        } catch (ErrorResponseException e) {
            if (NOT_FOUND_CODES.contains(e.errorResponse().code())) {
                throw new StorageObjectNotFoundException("Arquivo não encontrado.");
            }
            throw new StorageException("Failed to read object from storage", e);
        } catch (Exception e) {
            throw new StorageException("Failed to read object from storage", e);
        }
    }

    @Override
    public void put(String folder, String objectName, InputStream content, long size, String contentType) {
        String key = StorageKeys.resolve(folder, objectName);
        try {
            rustfsClient.putObject(PutObjectArgs.builder()
                    .bucket(rootBucket)
                    .object(key)
                    .stream(content, size, size < 0 ? PART_SIZE : -1)
                    .contentType(contentType)
                    .build());
        } catch (Exception e) {
            throw new StorageException("Failed to write object to storage", e);
        }
    }

    @Override
    public void delete(String folder, String objectName) {
        String key = StorageKeys.resolve(folder, objectName);
        try {
            rustfsClient.removeObject(RemoveObjectArgs.builder()
                    .bucket(rootBucket)
                    .object(key)
                    .build());
        } catch (Exception e) {
            throw new StorageException("Failed to delete object from storage", e);
        }
    }

    @Override
    public void moveToPermanentFolder(String folder, String oldObjectName, String newObjectName) {
        String oldPath = StorageKeys.resolve(folder, oldObjectName);
        String newPath = StorageKeys.resolve(folder, newObjectName);
        try {
            rustfsClient.copyObject(CopyObjectArgs.builder()
                    .source(CopySource.builder().bucket(rootBucket).object(oldPath).build())
                    .bucket(rootBucket)
                    .object(newPath)
                    .build());

            rustfsClient.removeObject(RemoveObjectArgs.builder()
                    .bucket(rootBucket)
                    .object(oldPath)
                    .build());
        } catch (Exception e) {
            throw new StorageException("Failed to move object in storage", e);
        }
    }

    /**
     * Só confere o bucket: ele é criado no console do RustFS, e o usuário da
     * aplicação tem permissão apenas sobre ele (sem s3:CreateBucket).
     */
    private void checkBucket(String bucketName) {
        try {
            if (!rustfsClient.bucketExists(BucketExistsArgs.builder().bucket(bucketName).build())) {
                LOGGER.errorf("Storage bucket '%s' does not exist. Create it in the RustFS console.", bucketName);
            }
        } catch (Exception e) {
            LOGGER.error("Failed to check storage bucket", e);
        }
    }
}
