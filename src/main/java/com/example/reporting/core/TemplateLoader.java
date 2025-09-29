package com.example.reporting.core;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

import java.io.FileInputStream;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;

@Component
public class TemplateLoader {

    private final Path root;

    public TemplateLoader(@Value("${reporting.template-root:.}") String templateRoot) {
        this.root = Path.of(templateRoot).toAbsolutePath().normalize();
    }

    public InputStream open(String path) {
        if (path == null || path.isBlank()) return null;
        try {
            if (path.startsWith("classpath:")) {
                String p = path.substring("classpath:".length());
                return new ClassPathResource(p).getInputStream();
            }
            Path p = Path.of(path);
            if (!p.isAbsolute()) {
                p = root.resolve(path).normalize();
            }
            if (!Files.exists(p)) {
                throw new IllegalArgumentException("Template file not found: " + p);
            }
            return new FileInputStream(p.toFile());
        } catch (Exception e) {
            throw new RuntimeException("Failed to open template: " + path, e);
        }
    }
}
