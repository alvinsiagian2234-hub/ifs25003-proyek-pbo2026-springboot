package org.delcom.ifs25003springbootdefectwise.domain;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Enforces Clean Architecture Dependency Rule: domain must not depend on Spring, Vaadin, JDBC, HTTP, or Jackson.
 */
class DependencyRuleTest {

    private static final List<String> FORBIDDEN_PREFIXES = List.of(
            "import org.springframework.",
            "import com.vaadin.",
            "import java.sql.",
            "import javax.sql.",
            "import java.net.http.",
            "import com.fasterxml.jackson.",
            "import tools.jackson."
    );

    @Test
    void domainLayerMustNotImportFrameworkOrInfrastructurePackages() throws IOException {
        Path domainDir = Path.of("src/main/java/org/delcom/ifs25003springbootdefectwise/domain");
        assertThat(Files.isDirectory(domainDir)).isTrue();

        try (Stream<Path> files = Files.walk(domainDir)) {
            List<Path> javaFiles = files.filter(p -> p.toString().endsWith(".java")).toList();
            assertThat(javaFiles).isNotEmpty();

            for (Path file : javaFiles) {
                List<String> lines = Files.readAllLines(file);
                for (String line : lines) {
                    String trimmed = line.trim();
                    for (String forbidden : FORBIDDEN_PREFIXES) {
                        assertThat(trimmed)
                                .withFailMessage("Dependency Rule violation in %s: %s", file, trimmed)
                                .doesNotStartWith(forbidden);
                    }
                }
            }
        }
    }
}
