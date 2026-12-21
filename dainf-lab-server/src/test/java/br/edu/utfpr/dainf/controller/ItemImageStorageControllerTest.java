package br.edu.utfpr.dainf.controller;

import br.edu.utfpr.dainf.shared.ApplicationTest;
import br.edu.utfpr.dainf.storage.StorageObjectNotFoundException;
import br.edu.utfpr.dainf.storage.StorageService;
import br.edu.utfpr.dainf.storage.StoredObject;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.io.ByteArrayInputStream;
import java.io.InputStream;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ApplicationTest
@AutoConfigureMockMvc
class ItemImageStorageControllerTest {

    private static final String URL = "/items/storage/images";
    private static final byte[] PNG = {(byte) 0x89, 'P', 'N', 'G'};

    @Autowired MockMvc mvc;
    @MockitoBean StorageService storageService;

    private static RequestPostProcessor as(String role) {
        return user("u").roles(role);
    }

    @Test
    void anyAuthenticatedRoleReadsAnImage() throws Exception {
        when(storageService.get("item", "12/foto.png"))
                .thenReturn(new StoredObject(new ByteArrayInputStream(PNG), "image/png", PNG.length));

        mvc.perform(get(URL).param("name", "12/foto.png").with(as("STUDENT")))
                .andExpect(status().isOk())
                .andExpect(content().contentType("image/png"))
                .andExpect(content().bytes(PNG))
                .andExpect(header().string("X-Content-Type-Options", "nosniff"))
                .andExpect(header().string("Cache-Control", containsString("private")));
    }

    @Test
    void legacyImageIsReadFromBucketRoot() throws Exception {
        when(storageService.get(null, "0a001dd51e6c47f891e64bdf479c876a.png"))
                .thenReturn(new StoredObject(new ByteArrayInputStream(PNG), "image/png", PNG.length));

        mvc.perform(get(URL).param("name", "0a001dd51e6c47f891e64bdf479c876a.png").with(as("STUDENT")))
                .andExpect(status().isOk())
                .andExpect(content().bytes(PNG));
    }

    @Test
    void readingRequiresAuthentication() throws Exception {
        mvc.perform(get(URL).param("name", "12/foto.png"))
                .andExpect(status().is(anyOf401or403()));
        verifyNoInteractions(storageService);
    }

    @Test
    void storedSvgIsServedAsBinary() throws Exception {
        when(storageService.get("item", "12/x.svg"))
                .thenReturn(new StoredObject(new ByteArrayInputStream("<svg/>".getBytes()), "image/svg+xml", 6));

        mvc.perform(get(URL).param("name", "12/x.svg").with(as("PROFESSOR")))
                .andExpect(status().isOk())
                .andExpect(content().contentType("application/octet-stream"));
    }

    @Test
    void missingImageIs404() throws Exception {
        when(storageService.get("item", "12/nao-existe.png"))
                .thenThrow(new StorageObjectNotFoundException("Arquivo não encontrado."));

        mvc.perform(get(URL).param("name", "12/nao-existe.png").with(as("STUDENT")))
                .andExpect(status().isNotFound());
    }

    @Test
    void pathTraversalIsRejected() throws Exception {
        mvc.perform(get(URL).param("name", "../segredo").with(as("ADMIN")))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(storageService);
    }

    @Test
    void adminUploadsToTempFolder() throws Exception {
        MockMultipartFile file = new MockMultipartFile("file", "Foto Placa.png", "image/png", PNG);

        mvc.perform(multipart(URL).file(file).with(as("ADMIN")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value(org.hamcrest.Matchers.matchesPattern("temp/[0-9a-f-]{36}_Foto_Placa\\.png")))
                .andExpect(jsonPath("$.bucket").value("item"))
                .andExpect(jsonPath("$.contentType").value("image/png"));

        verify(storageService).put(eq("item"), startsWith("temp/"), any(InputStream.class), eq((long) PNG.length), eq("image/png"));
    }

    @Test
    void labTechnicianCanUpload() throws Exception {
        MockMultipartFile file = new MockMultipartFile("file", "a.jpg", "image/jpeg", PNG);
        mvc.perform(multipart(URL).file(file).with(as("LAB_TECHNICIAN")))
                .andExpect(status().isCreated());
    }

    @Test
    void studentsAndProfessorsCannotUpload() throws Exception {
        MockMultipartFile file = new MockMultipartFile("file", "a.png", "image/png", PNG);
        for (String role : new String[]{"STUDENT", "PROFESSOR"}) {
            mvc.perform(multipart(URL).file(file).with(as(role)))
                    .andExpect(status().isForbidden());
        }
        verifyNoInteractions(storageService);
    }

    @Test
    void nonImageUploadIsRejected() throws Exception {
        MockMultipartFile svg = new MockMultipartFile("file", "x.svg", "image/svg+xml", "<svg/>".getBytes());
        mvc.perform(multipart(URL).file(svg).with(as("ADMIN")))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(storageService);
    }

    @Test
    void deleteOnlyTouchesTempImages() throws Exception {
        mvc.perform(delete(URL).param("name", "temp/abc_a.png").with(as("ADMIN")))
                .andExpect(status().isNoContent());
        verify(storageService).delete("item", "temp/abc_a.png");

        mvc.perform(delete(URL).param("name", "12/a.png").with(as("ADMIN")))
                .andExpect(status().isBadRequest());
        verifyNoMoreInteractions(storageService);
    }

    @Test
    void studentsCannotDelete() throws Exception {
        mvc.perform(delete(URL).param("name", "temp/abc_a.png").with(as("STUDENT")))
                .andExpect(status().isForbidden());
        verifyNoInteractions(storageService);
    }

    private static org.hamcrest.Matcher<Integer> anyOf401or403() {
        return org.hamcrest.Matchers.anyOf(org.hamcrest.Matchers.is(401), org.hamcrest.Matchers.is(403));
    }

    private static org.hamcrest.Matcher<String> containsString(String s) {
        return org.hamcrest.Matchers.containsString(s);
    }
}
