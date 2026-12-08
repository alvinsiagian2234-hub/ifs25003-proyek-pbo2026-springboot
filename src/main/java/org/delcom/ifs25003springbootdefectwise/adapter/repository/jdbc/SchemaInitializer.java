package org.delcom.ifs25003springbootdefectwise.adapter.repository.jdbc;

import org.delcom.ifs25003springbootdefectwise.domain.exception.DomainException;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

public class SchemaInitializer {

    private final JdbcHelper jdbc;
    private final String schemaResourcePath;

    public SchemaInitializer(JdbcHelper jdbc) {
        this(jdbc, "schema.sql");
    }

    public SchemaInitializer(JdbcHelper jdbc, String schemaResourcePath) {
        this.jdbc = jdbc;
        this.schemaResourcePath = schemaResourcePath;
    }

    public void initialize() {
        try (InputStream is = openResource()) {
            if (is == null) {
                throw new DomainException("Resource schema database tidak ditemukan: " + schemaResourcePath);
            }
            String sql = new String(is.readAllBytes(), StandardCharsets.UTF_8);
            jdbc.executeScript(sql);
        } catch (IOException ex) {
            throw new DomainException("Gagal membaca schema database.", ex);
        }
    }

    InputStream openResource() {
        return getClass().getClassLoader().getResourceAsStream(schemaResourcePath);
    }
}
