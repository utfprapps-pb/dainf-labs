package br.edu.utfpr.dainf.storage.rustfs;

import io.minio.MinioClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Cliente S3 do RustFS. O RustFS é compatível com a API S3, então usa o SDK Java
 * {@code io.minio} (Apache-2.0) apenas como cliente S3 genérico; não há servidor MinIO.
 */
@Configuration
public class RustFSConfig {

    @Value("${storage.url}")
    private String url;

    @Value("${storage.access.key}")
    private String accessKey;

    @Value("${storage.access.secret}")
    private String accessSecret;

    @Bean
    public MinioClient rustfsClient() {
        return MinioClient.builder()
                .endpoint(url)
                .credentials(accessKey, accessSecret)
                .build();
    }
}
