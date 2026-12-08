package gr.aueb.cf.hireflow.model;

public record StoredFile(String fileName, String contentType, long sizeBytes, String storagePath) {
    public StoredFile {
        if (fileName == null || fileName.isBlank()) throw new IllegalArgumentException("fileName is required");
        if (storagePath == null || storagePath.isBlank()) throw new IllegalArgumentException("storagePath is required");
        if (sizeBytes <= 0) throw new IllegalArgumentException("An empty file cannot be submitted");
    }
}
