package com.masterypath;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;

@SpringBootApplication
public class MasteryPathApplication {

    public static void main(String[] args) {
        String dataDir = System.getenv().getOrDefault("MASTERYPATH_DATA_DIR", "data");
        try {
            Files.createDirectories(Path.of(dataDir));
        } catch (IOException e) {
            throw new UncheckedIOException("无法创建数据目录: " + dataDir, e);
        }
        SpringApplication.run(MasteryPathApplication.class, args);
    }
}
