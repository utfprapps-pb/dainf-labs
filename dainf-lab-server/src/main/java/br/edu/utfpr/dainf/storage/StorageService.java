package br.edu.utfpr.dainf.storage;

import java.io.InputStream;

/**
 * Armazenamento de objetos (RustFS/S3). O navegador nunca fala com o storage:
 * todo acesso passa pela API, que aplica autenticação e perfis.
 *
 * <p>{@code folder} é a pasta lógica dentro do bucket (ex.: "item") e
 * {@code objectName} o caminho relativo a ela (ex.: "temp/abc_foto.png").
 * {@code folder} nulo aponta para a raiz do bucket (imagens legadas).
 */
public interface StorageService {

    /**
     * Abre o objeto para leitura. O chamador deve fechar {@link StoredObject#content()}.
     *
     * @throws StorageObjectNotFoundException se o objeto não existir
     */
    StoredObject get(String folder, String objectName);

    void put(String folder, String objectName, InputStream content, long size, String contentType);

    void delete(String folder, String objectName);

    /**
     * Moves a file from a temporary folder to a permanent folder.
     * Each bucket has a temporary folder inside it.
     */
    void moveToPermanentFolder(String folder, String oldObjectName, String newObjectName);
}
