package gr.aueb.cf.galaxis.api;

import gr.aueb.cf.galaxis.core.exceptions.EntityNotFoundException;
import gr.aueb.cf.galaxis.service.IFileStorageService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Duration;

@RestController
@RequestMapping("/api/images")
@RequiredArgsConstructor
@Tag(name = "Images", description = "Profile pictures and company logos")
public class ImageRestController {
    private final IFileStorageService fileStorageService;

    // Κάθε ανέβασμα παίρνει νέο τυχαίο όνομα, άρα η εικόνα δεν αλλάζει ποτέ και κρατιέται στην cache.
    @Operation(summary = "An uploaded image, by the name that avatar or logo gives")
    @GetMapping("/{name}")
    public ResponseEntity<Resource> getImage(@PathVariable String name) throws EntityNotFoundException {
        IFileStorageService.StoredImage image = fileStorageService.loadImage(name);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(image.contentType()))
                .cacheControl(CacheControl.maxAge(Duration.ofDays(365)).cachePublic().immutable())
                .header("X-Content-Type-Options", "nosniff")
                .body(image.resource());
    }
}
