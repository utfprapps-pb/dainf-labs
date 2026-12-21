package br.edu.utfpr.dainf.storage;

import br.edu.utfpr.dainf.exception.WarnException;

import java.util.Locale;
import java.util.Set;
import java.util.UUID;

/**
 * Regras de nomes de objetos. O nome vem do cliente, então é validado antes de
 * virar chave no bucket: sem isso um "../" sairia da pasta "item".
 */
public final class StorageKeys {

    public static final String TEMP_PREFIX = "temp/";

    private static final int MAX_NAME_LENGTH = 512;
    private static final int MAX_ORIGINAL_NAME_LENGTH = 100;

    /** Formatos aceitos no upload. SVG fica de fora: pode carregar script. */
    private static final Set<String> ALLOWED_IMAGE_TYPES = Set.of(
            "image/jpeg", "image/png", "image/gif", "image/webp", "image/bmp", "image/avif");

    private StorageKeys() {
    }

    /**
     * Monta "folder/objectName" depois de validar as duas partes. Com {@code folder}
     * nulo, o objeto fica na raiz do bucket (imagens legadas, ver {@link #folderFor}).
     */
    public static String resolve(String folder, String objectName) {
        return folder == null ? validate(objectName) : validate(folder) + "/" + validate(objectName);
    }

    /**
     * Pasta de uma imagem de item pelo nome salvo no banco. Imagens do sistema
     * antigo (bucket "local" no banco) têm nome sem pasta ("abc123.png") e foram
     * migradas para a raiz do bucket; as atuais ficam em "item/" ("temp/..." ou "{id}/...").
     */
    public static String folderFor(String imageName, String imageFolder) {
        return validate(imageName).contains("/") ? imageFolder : null;
    }

    public static String validate(String name) {
        if (name == null || name.isBlank() || name.length() > MAX_NAME_LENGTH) {
            throw new WarnException("Nome de arquivo inválido.");
        }
        if (name.startsWith("/") || name.endsWith("/") || name.contains("\\")) {
            throw new WarnException("Nome de arquivo inválido.");
        }
        for (String segment : name.split("/", -1)) {
            if (segment.isEmpty() || segment.equals(".") || segment.equals("..")) {
                throw new WarnException("Nome de arquivo inválido.");
            }
        }
        for (int i = 0; i < name.length(); i++) {
            if (Character.isISOControl(name.charAt(i))) {
                throw new WarnException("Nome de arquivo inválido.");
            }
        }
        return name;
    }

    /** Nome temporário gerado pela API: "temp/{uuid}_{nome-original-saneado}". */
    public static String newTempName(String originalFilename) {
        return TEMP_PREFIX + UUID.randomUUID() + "_" + sanitize(originalFilename);
    }

    static String sanitize(String originalFilename) {
        String base = originalFilename == null ? "" : originalFilename;
        int slash = Math.max(base.lastIndexOf('/'), base.lastIndexOf('\\'));
        base = base.substring(slash + 1);
        String clean = base.replaceAll("[^A-Za-z0-9._-]", "_").replaceAll("^\\.+", "");
        if (clean.length() > MAX_ORIGINAL_NAME_LENGTH) {
            clean = clean.substring(clean.length() - MAX_ORIGINAL_NAME_LENGTH);
        }
        return clean.isEmpty() ? "imagem" : clean;
    }

    public static boolean isAllowedImageType(String contentType) {
        return contentType != null && ALLOWED_IMAGE_TYPES.contains(normalizeType(contentType));
    }

    /**
     * Tipo enviado na leitura. Só formatos de imagem conhecidos saem como imagem;
     * o resto (inclusive SVG antigo) sai como binário para o navegador não interpretar.
     */
    public static String safeResponseType(String storedType) {
        return isAllowedImageType(storedType) ? normalizeType(storedType) : "application/octet-stream";
    }

    private static String normalizeType(String contentType) {
        int semicolon = contentType.indexOf(';');
        String type = semicolon >= 0 ? contentType.substring(0, semicolon) : contentType;
        return type.trim().toLowerCase(Locale.ROOT);
    }
}
