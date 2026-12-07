package com.lapx.loader;

import com.lapx.config.LapxProperties;
import com.lapx.engine.SearchEngine;
import com.lapx.repository.LaptopRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

/** On startup: import CSV (if DB empty) then build the in-memory search structures. */
@Slf4j
@Component
@RequiredArgsConstructor
public class StartupInitializer implements ApplicationRunner {

    private final CsvLaptopLoader csvLaptopLoader;
    private final LaptopRepository laptopRepository;
    private final SearchEngine searchEngine;
    private final LapxProperties properties;
    private final Environment environment;

    @Override
    public void run(ApplicationArguments args) throws Exception {
        if (environment.containsProperty("lapx.import.file")) return;   // import-script mode: see ImportRunner
        if (properties.data().loadOnStartup()) {
            csvLaptopLoader.loadIfEmpty();
        }
        searchEngine.build(laptopRepository.findAll());
        log.info("Search engine built");
    }
}
