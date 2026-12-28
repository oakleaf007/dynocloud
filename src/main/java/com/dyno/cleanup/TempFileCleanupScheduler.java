
package com.dyno.cleanup;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.Duration;
import java.time.Instant;
import java.util.stream.Stream;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.dyno.service.impl.PreviewFileRegistry;

@Component
public class TempFileCleanupScheduler {

    private static final Logger log =
            LoggerFactory.getLogger(TempFileCleanupScheduler.class);

    private static final Path TEMP_DIR =
            Paths.get(System.getProperty("java.io.tmpdir"));

    private static final String FILE_PREFIX =
            "dynocloud-download-";

    private static final String FILE_SUFFIX = ".dec";

    private static final Duration MAX_AGE =
            Duration.ofHours(1);



	@Scheduled(fixedDelay = 600000)
    public void cleanupTempFiles() {

        Instant cutoff = Instant.now().minus(MAX_AGE);

        int deleted = 0;
        
        

        try (Stream<Path> files = Files.list(TEMP_DIR)) {

            for (Path file : files.toList()) {

                String filename = file.getFileName().toString();

                if (!filename.startsWith(FILE_PREFIX)
                        || !filename.endsWith(FILE_SUFFIX)) {
                    continue;
                }

                try {

                    Instant lastModified = Files
                            .getLastModifiedTime(file)
                            .toInstant();

                    if (lastModified.isBefore(cutoff)) {

                        if (Files.deleteIfExists(file)) {
                        
                            deleted++;

                            log.info(
                                "Deleted expired DynoCloud temp file: {}",
                                filename
                            );
                        }
                    }

                } catch (IOException ex) {

                    log.warn(
                        "Could not clean temp file: {}",
                        filename,
                        ex
                    );
                }
            }

            log.info(
                "Temp file cleanup completed. Deleted: {}",
                deleted
            );

        } catch (IOException ex) {

            log.error(
                "Failed to scan DynoCloud temporary directory: {}",
                TEMP_DIR,
                ex
            );
        }
    }
}
