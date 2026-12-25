package com.cyberseva.util;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/**
 * Centralized configuration loader.
 * Priority order: Environment Variables -> JVM System Properties -> External config file -> Classpath config.properties -> Safe defaults.
 * No production passwords are hardcoded in Java source.
 */
public final class AppConfig {
    private static final Logger LOG = LoggerFactory.getLogger(AppConfig.class);
    private static final Properties FILE_PROPS = loadProperties();

    private AppConfig() {
    }

    private static Properties loadProperties() {
        Properties props = new Properties();
        String externalPath = System.getProperty("cyberseva.config", System.getenv("CYBERSEVA_CONFIG"));
        if (externalPath != null && !externalPath.isBlank()) {
            Path path = Path.of(externalPath);
            if (Files.isRegularFile(path)) {
                try (InputStream in = Files.newInputStream(path)) {
                    props.load(in);
                    LOG.info("Loaded external configuration from {}", path.toAbsolutePath());
                    return props;
                } catch (IOException ex) {
                    LOG.warn("Unable to read external config file: {}", ex.getMessage());
                }
            }
        }
        try (InputStream in = AppConfig.class.getClassLoader().getResourceAsStream("config.properties")) {
            if (in != null) {
                props.load(in);
                LOG.info("Loaded classpath config.properties");
            }
        } catch (IOException ex) {
            LOG.warn("Unable to read classpath config.properties: {}", ex.getMessage());
        }
        return props;
    }

    private static String getValue(String envKey, String propKey, String defaultValue) {
        String env = System.getenv(envKey);
        if (env != null && !env.isBlank()) {
            return env.trim();
        }
        String sys = System.getProperty(propKey);
        if (sys != null && !sys.isBlank()) {
            return sys.trim();
        }
        String fileVal = FILE_PROPS.getProperty(propKey);
        if (fileVal != null && !fileVal.isBlank()) {
            return fileVal.trim();
        }
        return defaultValue;
    }

    public static String getDbUrl() {
        return getValue("CYBERSEVA_DB_URL", "db.url",
                "jdbc:mysql://localhost:3306/cyberseva?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=Asia/Kolkata");
    }

    public static String getDbDriver() {
        return getValue("CYBERSEVA_DB_DRIVER", "db.driver", "com.mysql.cj.jdbc.Driver");
    }

    public static boolean isAutoSeedEnabled() {
        return Boolean.parseBoolean(getValue("CYBERSEVA_AUTO_SEED", "db.autoSeed", "false"));
    }

    public static String getDbUsername() {
        return getValue("CYBERSEVA_DB_USER", "db.username", "cyberseva_app");
    }

    public static String getDbPassword() {
        String env = System.getenv("CYBERSEVA_DB_PASSWORD");
        if (env != null) {
            return env;
        }
        String sys = System.getProperty("db.password");
        if (sys != null) {
            return sys;
        }
        return FILE_PROPS.getProperty("db.password", "");
    }

    public static int getDbPoolMaxSize() {
        return parseInt(getValue("CYBERSEVA_DB_POOL_MAX", "db.pool.maxSize", "10"), 10);
    }

    public static int getDbPoolMinIdle() {
        return parseInt(getValue("CYBERSEVA_DB_POOL_MIN", "db.pool.minIdle", "2"), 2);
    }

    public static Path getUploadBaseDir() {
        String fallback = Path.of(System.getProperty("user.home"), "cyberseva-storage").toString();
        return Path.of(getValue("CYBERSEVA_UPLOAD_DIR", "upload.baseDir", fallback))
                .toAbsolutePath()
                .normalize();
    }

    public static long getMaxFileSizeBytes() {
        return parseLong(getValue("CYBERSEVA_MAX_FILE_BYTES", "upload.maxFileSizeBytes", "5242880"), 5L * 1024L * 1024L);
    }

    public static int getRetentionDaysAfterCompletion() {
        return parseInt(getValue("CYBERSEVA_RETENTION_DAYS", "upload.retentionDaysAfterCompletion", "30"), 30);
    }

    public static int getDocumentAccessDays() {
        return parseInt(getValue("CYBERSEVA_DOC_ACCESS_DAYS", "upload.documentAccessDays", "45"), 45);
    }

    public static boolean isCookieSecure() {
        return Boolean.parseBoolean(getValue("CYBERSEVA_COOKIE_SECURE", "security.cookie.secure", "false"));
    }

    public static int getBcryptCost() {
        int cost = parseInt(getValue("CYBERSEVA_BCRYPT_COST", "security.bcrypt.cost", "12"), 12);
        return Math.max(4, Math.min(cost, 15));
    }

    public static int getMaxLoginAttempts() {
        return parseInt(getValue("CYBERSEVA_MAX_LOGIN_ATTEMPTS", "security.login.maxAttempts", "5"), 5);
    }

    public static int getLoginLockMinutes() {
        return parseInt(getValue("CYBERSEVA_LOGIN_LOCK_MINUTES", "security.login.lockMinutes", "15"), 15);
    }

    public static int getIpMaxLoginAttempts() {
        return parseInt(getValue("CYBERSEVA_IP_MAX_LOGIN_ATTEMPTS", "security.login.ipMaxAttempts", "15"), 15);
    }

    private static int parseInt(String raw, int fallback) {
        try {
            return Integer.parseInt(raw);
        } catch (NumberFormatException ex) {
            return fallback;
        }
    }

    private static long parseLong(String raw, long fallback) {
        try {
            return Long.parseLong(raw);
        } catch (NumberFormatException ex) {
            return fallback;
        }
    }
}
