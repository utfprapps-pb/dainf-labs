package br.edu.utfpr.dainf.controller;

import br.edu.utfpr.dainf.dto.ItemDTO;
import br.edu.utfpr.dainf.enums.UserRole;
import br.edu.utfpr.dainf.model.Item;
import br.edu.utfpr.dainf.repository.ItemRepository;
import br.edu.utfpr.dainf.search.request.SearchRequest;
import br.edu.utfpr.dainf.search.SearchHandler;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import br.edu.utfpr.dainf.service.InventoryService;
import br.edu.utfpr.dainf.service.ItemService;
import br.edu.utfpr.dainf.shared.CrudController;
import br.edu.utfpr.dainf.exception.WarnException;
import br.edu.utfpr.dainf.storage.StorageKeys;
import br.edu.utfpr.dainf.storage.StorageService;
import br.edu.utfpr.dainf.storage.StoredObject;
import jakarta.annotation.security.RolesAllowed;
import org.springframework.core.io.InputStreamResource;
import org.springframework.data.web.PagedModel;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.time.Duration;

@RestController
@RequestMapping("items")
@RolesAllowed({UserRole.ADMIN, UserRole.LAB_TECHNICIAN})
public class ItemController extends CrudController<Long, Item, ItemDTO, ItemRepository, ItemService> {

    /** Pasta das imagens de item dentro do bucket (mesma usada pelo ItemService). */
    static final String IMAGE_FOLDER = "item";

    private final StorageService storageService;
    private final InventoryService inventoryService;

    public ItemController(StorageService storageService, InventoryService inventoryService) {
        super(Item.class, ItemDTO.class);
        this.storageService = storageService;
        this.inventoryService = inventoryService;
    }

    @Override
    @PostMapping("/search")
    @RolesAllowed({UserRole.ADMIN, UserRole.LAB_TECHNICIAN, UserRole.PROFESSOR, UserRole.STUDENT})
    public ResponseEntity<PagedModel<ItemDTO>> search(@RequestBody @Valid SearchRequest request) {
        return super.search(request);
    }

    /**
     * Imagem de item, lida do RustFS pela API. Qualquer usuário autenticado pode ver.
     * Os cabeçalhos impedem que o navegador interprete o conteúdo como página.
     */
    @RolesAllowed({UserRole.ADMIN, UserRole.LAB_TECHNICIAN, UserRole.PROFESSOR, UserRole.STUDENT})
    @GetMapping("/storage/images")
    public ResponseEntity<InputStreamResource> getImage(@RequestParam String name) {
        StoredObject object = storageService.get(StorageKeys.folderFor(name, IMAGE_FOLDER), name);
        ResponseEntity.BodyBuilder response = ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(StorageKeys.safeResponseType(object.contentType())))
                .cacheControl(CacheControl.maxAge(Duration.ofHours(1)).cachePrivate())
                .header("X-Content-Type-Options", "nosniff")
                .header("Content-Security-Policy", "default-src 'none'; sandbox");
        if (object.size() >= 0) {
            response.contentLength(object.size());
        }
        return response.body(new InputStreamResource(object.content()));
    }

    /**
     * Upload de imagem (só ADMIN e LAB_TECHNICIAN, pelo @RolesAllowed da classe).
     * O arquivo vai para "temp/" e é movido para a pasta do item ao salvá-lo.
     */
    @PostMapping(path = "/storage/images", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<StoredImage> uploadImage(@RequestParam("file") MultipartFile file) throws IOException {
        if (file.isEmpty()) {
            throw new WarnException("Arquivo vazio.");
        }
        if (!StorageKeys.isAllowedImageType(file.getContentType())) {
            throw new WarnException("Formato de imagem não suportado. Use JPEG, PNG, GIF, WebP, BMP ou AVIF.");
        }
        String name = StorageKeys.newTempName(file.getOriginalFilename());
        try (InputStream content = file.getInputStream()) {
            storageService.put(IMAGE_FOLDER, name, content, file.getSize(), file.getContentType());
        }
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(new StoredImage(name, IMAGE_FOLDER, file.getContentType()));
    }

    /** Remove imagem ainda não vinculada a um item (pasta "temp/"). */
    @DeleteMapping("/storage/images")
    public ResponseEntity<Void> deleteImage(@RequestParam String name) {
        if (!StorageKeys.validate(name).startsWith(StorageKeys.TEMP_PREFIX)) {
            throw new WarnException("Só imagens temporárias podem ser removidas por aqui.");
        }
        storageService.delete(IMAGE_FOLDER, name);
        return ResponseEntity.noContent().build();
    }

    public record StoredImage(String name, String bucket, String contentType) {}

    public record ActiveRequest(@NotNull Boolean active) {}

    @PutMapping("/{id}/active")
    public ResponseEntity<ItemDTO> changeActive(@PathVariable Long id, @RequestBody @Valid ActiveRequest request) {
        return ResponseEntity.ok(toDto(service.changeActive(id, request.active())));
    }

    @PostMapping("/search/all")
    public ResponseEntity<PagedModel<ItemDTO>> searchAll(@RequestBody @Valid SearchRequest request) {
        return ResponseEntity.ok(toPageDTO(service.searchAll(request), SearchHandler.getPageable(request)));
    }

    @Override
    public ItemDTO toDto(Item entity) {
        ItemDTO dto = super.toDto(entity);
        dto.setQuantity(inventoryService.getItemQuantity(entity));
        return dto;
    }
}
