package gr.aueb.cf.hireflow.service;

import gr.aueb.cf.hireflow.core.exceptions.EntityInvalidArgumentException;
import gr.aueb.cf.hireflow.core.exceptions.EntityNotFoundException;
import gr.aueb.cf.hireflow.model.Application;
import gr.aueb.cf.hireflow.model.StoredFile;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Clock;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.UUID;

@Service
@Slf4j
public class FileStorageService implements IFileStorageService {
    private static final byte[] PDF_SIGNATURE = "%PDF-".getBytes(StandardCharsets.US_ASCII);
    private static final int MAX_NAME_LENGTH = 255;

    private final Path root;
    private final Clock clock;

    public FileStorageService(@Value("${app.storage.upload-dir}") String uploadDir, Clock clock) {
        this.root = Path.of(uploadDir).toAbsolutePath().normalize();
        this.clock = clock;
    }

    @Override
    public StoredFile storeCv(MultipartFile file) throws EntityInvalidArgumentException {
        if (file == null || file.isEmpty()) {
            throw new EntityInvalidArgumentException("Cv", "A CV is required");
        }
        if (file.getSize() > Application.MAX_CV_BYTES) {
            throw new EntityInvalidArgumentException("Cv", "The CV must be at most 5 MB");
        }
        if (!startsWithPdfSignature(file)) {
            throw new EntityInvalidArgumentException("Cv", "The CV must be a PDF file");
        }

        LocalDate today = LocalDate.now(clock);
        String relative = "%d/%02d/%s.pdf".formatted(today.getYear(), today.getMonthValue(), UUID.randomUUID());
        Path target = root.resolve(relative);
        try (InputStream in = file.getInputStream()) {
            Files.createDirectories(target.getParent());
            Files.copy(in, target, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            throw new UncheckedIOException("Could not store the CV", e);
        }
        log.info("CV stored path={} bytes={}", relative, file.getSize());
        return new StoredFile(cleanName(file.getOriginalFilename()), Application.CV_CONTENT_TYPE, file.getSize(), relative);
    }

    @Override
    public Resource load(String storagePath) throws EntityNotFoundException {
        Path file = root.resolve(storagePath).normalize();
        if (!file.startsWith(root) || !Files.isRegularFile(file)) {
            throw new EntityNotFoundException("Cv", "The CV file is missing");
        }
        return new FileSystemResource(file);
    }

    @Override
    public void delete(String storagePath) {
        try {
            Path file = root.resolve(storagePath).normalize();
            if (file.startsWith(root)) {
                Files.deleteIfExists(file);
            }
        } catch (IOException | RuntimeException e) {
            log.warn("Could not delete CV path={}: {}", storagePath, e.getMessage());
        }
    }

    private static boolean startsWithPdfSignature(MultipartFile file) {
        try (InputStream in = file.getInputStream()) {
            return Arrays.equals(in.readNBytes(PDF_SIGNATURE.length), PDF_SIGNATURE);
        } catch (IOException e) {
            return false;
        }
    }

    private static String cleanName(String original) {
        String name = StringUtils.getFilename(StringUtils.cleanPath(original == null ? "" : original.replace('\\', '/')));
        if (name == null || name.isBlank()) {
            return "cv.pdf";
        }
        return name.length() > MAX_NAME_LENGTH ? name.substring(name.length() - MAX_NAME_LENGTH) : name;
    }
}
