package com.cyberseva.util;

import com.cyberseva.service.RetentionCleanupService;
import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.annotation.WebListener;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * Manages application lifecycle: starts scheduled document retention cleanup
 * and cleanly closes HikariCP pool on Tomcat shutdown.
 */
@WebListener
public class AppLifecycleListener implements ServletContextListener {
    private static final Logger LOG = LoggerFactory.getLogger(AppLifecycleListener.class);
    private ScheduledExecutorService scheduler;

    @Override
    public void contextInitialized(ServletContextEvent sce) {
        try {
            FileUploadUtil.ensureBaseDirectory(AppConfig.getUploadBaseDir());
        } catch (Exception ex) {
            LOG.warn("Could not pre-create upload directory {}: {}", AppConfig.getUploadBaseDir(), ex.getMessage());
        }
        DevH2Seeder.seedIfEnabled();
        scheduler = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "cyberseva-retention-cleanup");
            t.setDaemon(true);
            return t;
        });
        RetentionCleanupService cleanup = new RetentionCleanupService();
        scheduler.scheduleAtFixedRate(() -> cleanup.purgeExpiredDocuments(null, "SYSTEM_SCHEDULER", "127.0.0.1", "Scheduler"),
                15, 60, TimeUnit.MINUTES);
        LOG.info("CyberSeva application initialized. Upload storage={}", AppConfig.getUploadBaseDir());
    }

    @Override
    public void contextDestroyed(ServletContextEvent sce) {
        if (scheduler != null) {
            scheduler.shutdownNow();
        }
        DatabaseConnection.shutdown();
        LOG.info("CyberSeva application shut down cleanly.");
    }
}
