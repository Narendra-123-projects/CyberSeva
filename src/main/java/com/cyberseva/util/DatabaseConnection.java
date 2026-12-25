package com.cyberseva.util;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.SQLException;

/**
 * Manages JDBC connections using HikariCP connection pooling.
 * Supports injecting a custom DataSource (e.g., H2 MySQL-mode for automated tests).
 */
public final class DatabaseConnection {
    private static final Logger LOG = LoggerFactory.getLogger(DatabaseConnection.class);
    private static volatile DataSource dataSource;

    private DatabaseConnection() {
    }

    public static synchronized void initialize(DataSource customDataSource) {
        shutdown();
        dataSource = customDataSource;
        LOG.info("DatabaseConnection initialized with custom DataSource: {}",
                customDataSource.getClass().getSimpleName());
    }

    private static DataSource getOrCreateDataSource() {
        DataSource ds = dataSource;
        if (ds == null) {
            synchronized (DatabaseConnection.class) {
                ds = dataSource;
                if (ds == null) {
                    HikariConfig config = new HikariConfig();
                    String url = AppConfig.getDbUrl();
                    String driver = AppConfig.getDbDriver();
                    config.setDriverClassName(driver);
                    config.setJdbcUrl(url);
                    config.setUsername(AppConfig.getDbUsername());
                    config.setPassword(AppConfig.getDbPassword());
                    config.setMaximumPoolSize(AppConfig.getDbPoolMaxSize());
                    config.setMinimumIdle(AppConfig.getDbPoolMinIdle());
                    config.setConnectionTimeout(10_000L);
                    config.setIdleTimeout(300_000L);
                    config.setMaxLifetime(1_800_000L);
                    config.setPoolName("CyberSevaPool");
                    if (url.startsWith("jdbc:mysql:")) {
                        config.addDataSourceProperty("cachePrepStmts", "true");
                        config.addDataSourceProperty("prepStmtCacheSize", "250");
                        config.addDataSourceProperty("prepStmtCacheSqlLimit", "2048");
                        config.addDataSourceProperty("useServerPrepStmts", "true");
                    }

                    dataSource = new HikariDataSource(config);
                    ds = dataSource;
                    LOG.info("Initialized HikariCP pool connecting as user '{}' to URL '{}'",
                            AppConfig.getDbUsername(), sanitizeUrl(url));
                }
            }
        }
        return ds;
    }

    public static Connection getConnection() throws SQLException {
        return getOrCreateDataSource().getConnection();
    }

    public static synchronized void shutdown() {
        if (dataSource instanceof HikariDataSource hikari && !hikari.isClosed()) {
            hikari.close();
            LOG.info("Closed HikariCP pool.");
        }
        dataSource = null;
    }

    private static String sanitizeUrl(String url) {
        int q = url.indexOf('?');
        return q > 0 ? url.substring(0, q) : url;
    }
}
