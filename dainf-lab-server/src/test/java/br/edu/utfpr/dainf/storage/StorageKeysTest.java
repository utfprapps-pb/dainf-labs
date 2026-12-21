package br.edu.utfpr.dainf.storage;

import br.edu.utfpr.dainf.exception.WarnException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.*;

class StorageKeysTest {

    @Test
    void resolveJoinsFolderAndName() {
        assertEquals("item/12/abc_foto da placa.jpg", StorageKeys.resolve("item", "12/abc_foto da placa.jpg"));
    }

    @Test
    void legacyFlatNamesLiveAtBucketRoot() {
        assertNull(StorageKeys.folderFor("0a001dd51e6c47f891e64bdf479c876a.png", "item"));
        assertEquals("0a001dd51e6c47f891e64bdf479c876a.png", StorageKeys.resolve(null, "0a001dd51e6c47f891e64bdf479c876a.png"));
        assertEquals("item", StorageKeys.folderFor("4/abc_foto.webp", "item"));
        assertEquals("item", StorageKeys.folderFor("temp/abc_foto.webp", "item"));
        assertThrows(WarnException.class, () -> StorageKeys.folderFor("..", "item"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", " ", "../secret", "temp/../../x", "/abs", "a//b", "a/", "a\\b", "./a", "a/\u0000b"})
    void rejectsNamesThatEscapeTheFolder(String name) {
        assertThrows(WarnException.class, () -> StorageKeys.validate(name));
    }

    @Test
    void rejectsNull() {
        assertThrows(WarnException.class, () -> StorageKeys.validate(null));
    }

    @Test
    void newTempNameIsUnderTempAndSanitized() {
        String name = StorageKeys.newTempName("../../Foto <da> placa.PNG");
        assertTrue(name.startsWith("temp/"));
        assertTrue(name.endsWith("_Foto__da__placa.PNG"), name);
        assertDoesNotThrow(() -> StorageKeys.validate(name));
    }

    @Test
    void sanitizeKeepsFallbackForEmptyNames() {
        assertEquals("imagem", StorageKeys.sanitize(null));
        assertEquals("imagem", StorageKeys.sanitize("..."));
        assertEquals("x.png", StorageKeys.sanitize("C:\\fotos\\x.png"));
    }

    @Test
    void onlyKnownImageTypesAreAccepted() {
        assertTrue(StorageKeys.isAllowedImageType("image/png"));
        assertTrue(StorageKeys.isAllowedImageType("IMAGE/JPEG; charset=binary"));
        assertFalse(StorageKeys.isAllowedImageType("image/svg+xml"));
        assertFalse(StorageKeys.isAllowedImageType("text/html"));
        assertFalse(StorageKeys.isAllowedImageType(null));
    }

    @Test
    void unsafeStoredTypesAreServedAsBinary() {
        assertEquals("image/webp", StorageKeys.safeResponseType("image/webp"));
        assertEquals("application/octet-stream", StorageKeys.safeResponseType("image/svg+xml"));
        assertEquals("application/octet-stream", StorageKeys.safeResponseType("text/html"));
        assertEquals("application/octet-stream", StorageKeys.safeResponseType(null));
    }
}
