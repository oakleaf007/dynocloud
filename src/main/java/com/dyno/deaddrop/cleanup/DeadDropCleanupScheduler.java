
package com.dyno.deaddrop.cleanup;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class DeadDropCleanupScheduler {

    private static final Logger LOG = LoggerFactory.getLogger(DeadDropCleanupScheduler.class);

    private final DeadDropCleanupService cleanupService;

    public DeadDropCleanupScheduler(DeadDropCleanupService cleanupService) {
        this.cleanupService = cleanupService;
    }

    @Scheduled(fixedDelayString = "${dynocloud.dead-drop.cleanup-delay:600000}")
    public void cleanup() {

        LOG.info("Starting Dead Drop cleanup");

        cleanupService.cleanupExpiredDrops();

        LOG.info("Dead Drop cleanup finished");
    }
}
