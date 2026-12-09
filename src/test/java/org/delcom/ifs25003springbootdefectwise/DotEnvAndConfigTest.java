package org.delcom.ifs25003springbootdefectwise;

import org.delcom.ifs25003springbootdefectwise.config.AppConfig;
import org.delcom.ifs25003springbootdefectwise.config.DatabaseConfig;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.ZoneId;
import java.util.Map;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

class DotEnvAndConfigTest {

    @Test
    void dotEnvLoadsValidEntriesAndIgnoresCommentsAndInvalidLines(@TempDir Path tempDir) throws IOException {
        String key1 = "DEFECTWISE_TEST_K1_" + System.nanoTime();
        String key2 = "DEFECTWISE_TEST_K2_" + System.nanoTime();
        String key3 = "DEFECTWISE_TEST_EXISTING_" + System.nanoTime();
        String key4 = "DEFECTWISE_TEST_SHORT_" + System.nanoTime();
        System.setProperty(key3, "keep-me");
        try {
            Path envFile = tempDir.resolve(".env");
            Files.writeString(envFile, """
                    # comment line
                    
                    INVALID_LINE_NO_EQUALS
                    =empty_key
                      =whitespace_key
                    %s="quoted value"
                    %s='single quoted'
                    %s=should_not_override
                    %s=x
                    """.formatted(key1, key2, key3, key4));

            Map<String, String> loaded = DotEnv.load(envFile);
            assertThat(loaded).containsEntry(key1, "quoted value")
                    .containsEntry(key2, "single quoted")
                    .containsEntry(key3, "should_not_override")
                    .containsEntry(key4, "x");
            assertThat(System.getProperty(key1)).isEqualTo("quoted value");
            assertThat(System.getProperty(key2)).isEqualTo("single quoted");
            assertThat(System.getProperty(key3)).isEqualTo("keep-me");
            assertThat(System.getProperty(key4)).isEqualTo("x");

            // Non-existent and null path
            assertThat(DotEnv.load(null)).isEmpty();
            assertThat(DotEnv.load(tempDir.resolve("missing.env"))).isEmpty();
            DotEnv.loadDefault();

            // Directory passed instead of file
            assertThat(DotEnv.load(tempDir)).isEmpty();
        } finally {
            System.clearProperty(key1);
            System.clearProperty(key2);
            System.clearProperty(key3);
            System.clearProperty(key4);
        }
    }

    @Test
    void dotEnvRespectsOsEnvAndUnmatchedQuotes(@TempDir Path tempDir) throws IOException {
        Path envFile = tempDir.resolve(".env");
        String existingEnvKey = System.getenv().keySet().iterator().next();
        String keyMismatch = "DEFECTWISE_MISMATCH_" + System.nanoTime();
        try {
            Files.writeString(envFile, existingEnvKey + "=ignored\n" + keyMismatch + "=\"unclosed\n"
                    + keyMismatch + "_S='unclosed\n");
            Map<String, String> loaded = DotEnv.load(envFile);
            assertThat(loaded).containsEntry(keyMismatch, "\"unclosed");
            assertThat(loaded).containsEntry(keyMismatch + "_S", "'unclosed");
            assertThat(System.getProperty(existingEnvKey)).isNull();

            Path badEncoding = tempDir.resolve("bad.env");
            Files.write(badEncoding, new byte[]{(byte) 0xFF, (byte) 0xFE});
            assertThatThrownBy(() -> DotEnv.load(badEncoding))
                    .isInstanceOf(IllegalStateException.class);
        } finally {
            System.clearProperty(keyMismatch);
            System.clearProperty(keyMismatch + "_S");
        }
    }

    @Test
    void databaseConfigResolvesZoneIdAndUploadsConfigurerRegistersHandler(@TempDir Path tempDir) {
        DatabaseConfig cfg = new DatabaseConfig("Asia/Jakarta");
        assertThat(cfg.getAppZoneId()).isEqualTo(ZoneId.of("Asia/Jakarta"));

        AppConfig appConfig = new AppConfig();
        WebMvcConfigurer webCfg = appConfig.uploadsResourceConfigurer(tempDir.toString());
        ResourceHandlerRegistry registry = mock(ResourceHandlerRegistry.class);
        ResourceHandlerRegistration registration = mock(ResourceHandlerRegistration.class);
        when(registry.addResourceHandler("/uploads/**")).thenReturn(registration);
        webCfg.addResourceHandlers(registry);
        verify(registry).addResourceHandler("/uploads/**");
        verify(registration).addResourceLocations(anyString());
    }
}
