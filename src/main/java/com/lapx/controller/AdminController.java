package com.lapx.controller;

import com.lapx.engine.SearchEngine;
import com.lapx.exception.BadRequestException;
import com.lapx.importer.LaptopCsvDbLoader;
import com.lapx.importer.LoadReport;
import com.lapx.repository.LaptopRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Map;

/** Load a merged CSV into the database + refresh the search index. All endpoints require a JWT. */
@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class AdminController {

    private static final Path DATA_DIR = Path.of("data").toAbsolutePath().normalize();

    private final LaptopCsvDbLoader loader;
    private final SearchEngine searchEngine;
    private final LaptopRepository laptopRepository;

    /**
     * Same as scripts/load-db.sh but inside the running server (also refreshes the search index).
     * {@code file} must be inside the backend's data/ folder, e.g. data/processed/lapx_merged_20261207_181500.csv
     */
    @PostMapping("/import")
    public LoadReport importCsv(@RequestParam String file,
                                @RequestParam(defaultValue = "false") boolean replace) throws IOException {
        Path path = Path.of(file).toAbsolutePath().normalize();
        if (!path.startsWith(DATA_DIR)) throw new BadRequestException("file must be inside " + DATA_DIR);
        LoadReport report = loader.load(path, replace);
        searchEngine.build(laptopRepository.findAll());
        return report;
    }

    /** Rebuild the in-memory search index after importing with the script. */
    @PostMapping("/reindex")
    public Map<String, Integer> reindex() {
        searchEngine.build(laptopRepository.findAll());
        return Map.of("documents", searchEngine.documentCount());
    }
}
