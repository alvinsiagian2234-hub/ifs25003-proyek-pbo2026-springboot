package org.delcom.ifs25003springbootdefectwise.adapter.storage;

import org.delcom.ifs25003springbootdefectwise.domain.exception.FileStorageException;
import org.delcom.ifs25003springbootdefectwise.domain.port.FileStorage;
import org.delcom.ifs25003springbootdefectwise.domain.valueobject.StoredFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

public class LocalFileStorage implements FileStorage {

    private static final Set<String> ALLOWED_EXTENSIONS = Set.of(".jpg", ".jpeg", ".png", ".webp");
    private static final Set<String> ALLOWED_CONTENT_TYPES = Set.of("image/jpeg", "image/png", "image/webp");
    private static final byte[] JPEG_MAGIC = new byte[]{(byte) 0xFF, (byte) 0xD8, (byte) 0xFF};
    private static final byte[] PNG_MAGIC = new byte[]{(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A};
    private static final byte[] RIFF_MAGIC = new byte[]{'R', 'I', 'F', 'F'};
    private static final byte[] WEBP_MAGIC = new byte[]{'W', 'E', 'B', 'P'};

    private final Path baseDir;
    private final long maxSizeBytes;

    public LocalFileStorage(Path baseDir, long maxSizeBytes) {
        this.baseDir = baseDir.toAbsolutePath().normalize();
        this.maxSizeBytes = maxSizeBytes;
    }

    @Override
    public StoredFile storeImage(String originalFileName, String contentType, byte[] data) {
        if (data == null || data.length == 0) {
            throw new FileStorageException("File gambar tidak boleh kosong.");
        }
        if (data.length > maxSizeBytes) {
            throw new FileStorageException("Ukuran file melebihi batas yang diizinkan.");
        }
        String ext = extractAllowedExtension(originalFileName);
        if (contentType == null || !ALLOWED_CONTENT_TYPES.contains(contentType.trim().toLowerCase(Locale.ROOT))) {
            throw new FileStorageException("Format file tidak didukung. Gunakan gambar JPEG, PNG, atau WebP.");
        }
        String detectedMime = detectMagicMime(data);
        if (detectedMime == null || !detectedMime.equals(contentType.trim().toLowerCase(Locale.ROOT))) {
            throw new FileStorageException("Isi file tidak sesuai dengan format gambar yang diizinkan.");
        }

        String randomName = UUID.randomUUID() + ext;
        Path target = resolveSafe(randomName);
        try {
            Files.createDirectories(baseDir);
            Files.write(target, data);
            return new StoredFile(randomName, detectedMime, data.length);
        } catch (IOException ex) {
            throw new FileStorageException("Gagal menyimpan file bukti ke penyimpanan.", ex);
        }
    }

    @Override
    public byte[] load(String relativePath) {
        Path resolved = resolveSafe(relativePath);
        if (!Files.isRegularFile(resolved)) {
            throw new FileStorageException("File bukti tidak ditemukan.");
        }
        try {
            return readBytes(resolved);
        } catch (IOException ex) {
            throw new FileStorageException("Gagal membaca file bukti.", ex);
        }
    }

    protected byte[] readBytes(Path path) throws IOException {
        return Files.readAllBytes(path);
    }

    @Override
    public void deleteQuietly(String relativePath) {
        if (relativePath == null || relativePath.isBlank()) {
            return;
        }
        Path candidate = baseDir.resolve(relativePath).normalize();
        if (!candidate.startsWith(baseDir) || candidate.equals(baseDir)) {
            return;
        }
        try {
            Files.deleteIfExists(candidate);
        } catch (IOException ignored) {
            // Cleanup best-effort: never fail main flow on quiet delete
        }
    }

    private Path resolveSafe(String relativePath) {
        if (relativePath == null || relativePath.isBlank()) {
            throw new FileStorageException("Path file tidak valid.");
        }
        Path resolved = baseDir.resolve(relativePath).normalize();
        if (!resolved.startsWith(baseDir) || resolved.equals(baseDir)) {
            throw new FileStorageException("Akses path file di luar direktori penyimpanan ditolak.");
        }
        return resolved;
    }

    private String extractAllowedExtension(String fileName) {
        if (fileName == null || fileName.isBlank()) {
            throw new FileStorageException("Nama file tidak valid.");
        }
        int dot = fileName.lastIndexOf('.');
        if (dot < 0) {
            throw new FileStorageException("Format file tidak didukung. Gunakan gambar JPEG, PNG, atau WebP.");
        }
        String ext = fileName.substring(dot).toLowerCase(Locale.ROOT);
        if (!ALLOWED_EXTENSIONS.contains(ext)) {
            throw new FileStorageException("Format file tidak didukung. Gunakan gambar JPEG, PNG, atau WebP.");
        }
        return ext;
    }

    private String detectMagicMime(byte[] d) {
        if (d.length >= 3 && Arrays.equals(d, 0, 3, JPEG_MAGIC, 0, 3)) {
            return "image/jpeg";
        }
        if (d.length >= 8 && Arrays.equals(d, 0, 8, PNG_MAGIC, 0, 8)) {
            return "image/png";
        }
        if (d.length >= 12 && Arrays.equals(d, 0, 4, RIFF_MAGIC, 0, 4) && Arrays.equals(d, 8, 12, WEBP_MAGIC, 0, 4)) {
            return "image/webp";
        }
        return null;
    }
}
