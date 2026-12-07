package com.lapx.importer;

import lombok.RequiredArgsConstructor;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

import java.nio.file.Path;

/**
 * Command-line DB-load mode, used by {@code scripts/load-db.sh}:
 * {@code java -jar lapx-backend.jar --spring.main.web-application-type=none --lapx.import.file=<csv> [--lapx.import.replace=true]}
 * Loads the file, prints the report and exits (no web server is started).
 */
@Component
@ConditionalOnProperty(name = ImportRunner.PROPERTY)
@RequiredArgsConstructor
public class ImportRunner implements ApplicationRunner {

    public static final String PROPERTY = "lapx.import.file";

    private final LaptopCsvDbLoader loader;
    private final ConfigurableApplicationContext context;
    private final Environment environment;

    @Override
    public void run(ApplicationArguments args) {
        int exitCode;
        try {
            boolean replace = environment.getProperty("lapx.import.replace", Boolean.class, false);
            LoadReport report = loader.load(Path.of(environment.getRequiredProperty(PROPERTY)), replace);
            System.out.println(report.toText());
            System.out.println("If the backend is running, refresh its search index: restart it, or call POST /api/admin/reindex");
            exitCode = 0;
        } catch (Exception e) {
            System.err.println("Load failed: " + e.getMessage());
            exitCode = 1;
        }
        final int code = exitCode;
        System.exit(SpringApplication.exit(context, () -> code));
    }
}
