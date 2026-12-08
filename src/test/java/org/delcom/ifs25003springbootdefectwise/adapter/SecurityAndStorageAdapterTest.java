package org.delcom.ifs25003springbootdefectwise.adapter;

import org.delcom.ifs25003springbootdefectwise.adapter.security.BcryptPasswordHasher;
import org.delcom.ifs25003springbootdefectwise.adapter.storage.LocalFileStorage;
import org.delcom.ifs25003springbootdefectwise.domain.exception.FileStorageException;
import org.delcom.ifs25003springbootdefectwise.domain.exception.ValidationException;
import org.delcom.ifs25003springbootdefectwise.domain.valueobject.StoredFile;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.*;

class SecurityAndStorageAdapterTest {

    private static final byte[] VALID_PNG = new byte[]{(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 0, 0};
    private static final byte[] VALID_JPEG = new byte[]{(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 0};
    private static final byte[] VALID_WEBP = new byte[]{'R', 'I', 'F', 'F', 0, 0, 0, 0, 'W', 'E', 'B', 'P', 0};

    @Test
    void bcryptPasswordHasherHashesAndMatchesSafely() {
        BcryptPasswordHasher hasher = new BcryptPasswordHasher();
        String hash = hasher.hash("MySecret123!");
        assertThat(hash).isNotEqualTo("MySecret123!").startsWith("$2");
        assertThat(hasher.matches("MySecret123!", hash)).isTrue();
        assertThat(hasher.matches("WrongPassword", hash)).isFalse();
        assertThat(hasher.matches(null, hash)).isFalse();
        assertThat(hasher.matches("x", null)).isFalse();
        assertThat(hasher.matches("x", "   ")).isFalse();

        assertThatThrownBy(() -> hasher.hash(null)).isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> hasher.hash("  ")).isInstanceOf(ValidationException.class);
    }

    @Test
    void localFileStorageStoresLoadsAndDeletesValidImages(@TempDir Path tempDir) {
        LocalFileStorage storage = new LocalFileStorage(tempDir, 1024);

        StoredFile png = storage.storeImage("defect.PNG", "image/png", VALID_PNG);
        assertThat(png.relativePath()).endsWith(".png").doesNotContain("defect");
        assertThat(png.contentType()).isEqualTo("image/png");
        assertThat(storage.load(png.relativePath())).isEqualTo(VALID_PNG);

        StoredFile jpg = storage.storeImage("photo.jpeg", "image/jpeg", VALID_JPEG);
        assertThat(storage.load(jpg.relativePath())).isEqualTo(VALID_JPEG);

        StoredFile webp = storage.storeImage("shot.webp", "image/webp", VALID_WEBP);
        assertThat(storage.load(webp.relativePath())).isEqualTo(VALID_WEBP);

        storage.deleteQuietly(png.relativePath());
        assertThatThrownBy(() -> storage.load(png.relativePath())).isInstanceOf(FileStorageException.class);

        // Safe no-ops for deleteQuietly
        storage.deleteQuietly(null);
        storage.deleteQuietly(" ");
        storage.deleteQuietly("../outside.png");
        storage.deleteQuietly(".");
    }

    @Test
    void localFileStorageRejectsInvalidFilesAndPathTraversal(@TempDir Path tempDir) throws IOException {
        LocalFileStorage storage = new LocalFileStorage(tempDir, 20);

        assertThatThrownBy(() -> storage.storeImage("a.png", "image/png", null)).isInstanceOf(FileStorageException.class);
        assertThatThrownBy(() -> storage.storeImage("a.png", "image/png", new byte[0])).isInstanceOf(FileStorageException.class);
        assertThatThrownBy(() -> storage.storeImage("a.png", "image/png", new byte[25])).isInstanceOf(FileStorageException.class);
        assertThatThrownBy(() -> storage.storeImage(null, "image/png", VALID_PNG)).isInstanceOf(FileStorageException.class);
        assertThatThrownBy(() -> storage.storeImage(" ", "image/png", VALID_PNG)).isInstanceOf(FileStorageException.class);
        assertThatThrownBy(() -> storage.storeImage("noext", "image/png", VALID_PNG)).isInstanceOf(FileStorageException.class);
        assertThatThrownBy(() -> storage.storeImage("evil.exe", "image/png", VALID_PNG)).isInstanceOf(FileStorageException.class);
        assertThatThrownBy(() -> storage.storeImage("a.png", null, VALID_PNG)).isInstanceOf(FileStorageException.class);
        assertThatThrownBy(() -> storage.storeImage("a.png", "application/pdf", VALID_PNG)).isInstanceOf(FileStorageException.class);

        // Spoofed magic bytes & mismatched MIME
        assertThatThrownBy(() -> storage.storeImage("fake.jpg", "image/jpeg", "not-an-image".getBytes()))
                .isInstanceOf(FileStorageException.class);
        assertThatThrownBy(() -> storage.storeImage("fake.jpg", "image/jpeg", VALID_PNG))
                .isInstanceOf(FileStorageException.class);
        assertThatThrownBy(() -> storage.storeImage("short.jpg", "image/jpeg", new byte[]{1, 2}))
                .isInstanceOf(FileStorageException.class);
        // Partial PNG/JPEG/WEBP header mismatch coverage
        assertThatThrownBy(() -> storage.storeImage("bad.jpg", "image/jpeg", new byte[]{(byte) 0xFF, 0, 0}))
                .isInstanceOf(FileStorageException.class);
        assertThatThrownBy(() -> storage.storeImage("bad2.jpg", "image/jpeg", new byte[]{(byte) 0xFF, (byte) 0xD8, 0}))
                .isInstanceOf(FileStorageException.class);
        assertThatThrownBy(() -> storage.storeImage("bad.png", "image/png", new byte[]{(byte) 0x89, 'P', 'N', 'X', 0, 0, 0, 0}))
                .isInstanceOf(FileStorageException.class);
        assertThatThrownBy(() -> storage.storeImage("bad.webp", "image/webp", new byte[]{'R', 'I', 'F', 'F', 0, 0, 0, 0, 'X', 'X', 'X', 'X'}))
                .isInstanceOf(FileStorageException.class);

        // Path traversal on load
        assertThatThrownBy(() -> storage.load(null)).isInstanceOf(FileStorageException.class);
        assertThatThrownBy(() -> storage.load(" ")).isInstanceOf(FileStorageException.class);
        assertThatThrownBy(() -> storage.load(".")).isInstanceOf(FileStorageException.class);
        assertThatThrownBy(() -> storage.load("../secret.txt")).isInstanceOf(FileStorageException.class);

        // IO error when baseDir is actually a regular file
        Path blocker = tempDir.resolve("file-as-dir");
        Files.writeString(blocker, "x");
        LocalFileStorage brokenStorage = new LocalFileStorage(blocker, 1024);
        assertThatThrownBy(() -> brokenStorage.storeImage("a.png", "image/png", VALID_PNG))
                .isInstanceOf(FileStorageException.class);

        // IO error on deleteQuietly (non-empty dir cannot be deleted)
        Path nonEmptyDir = tempDir.resolve("sub");
        Files.createDirectories(nonEmptyDir);
        Files.writeString(nonEmptyDir.resolve("child.txt"), "hi");
        storage.deleteQuietly("sub");
        assertThat(Files.isDirectory(nonEmptyDir)).isTrue();

        // IO error on load
        StoredFile ok = storage.storeImage("readfail.png", "image/png", VALID_PNG);
        LocalFileStorage failReadStorage = new LocalFileStorage(tempDir, 1024) {
            @Override
            protected byte[] readBytes(Path path) throws IOException {
                throw new IOException("disk read error");
            }
        };
        assertThatThrownBy(() -> failReadStorage.load(ok.relativePath()))
                .isInstanceOf(FileStorageException.class);
    }
}
