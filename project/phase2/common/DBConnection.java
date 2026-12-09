package com.devlog.common;

import java.io.File;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * Phase 2 — DBConnection.java
 *
 * Singleton-style JDBC connection factory for DevLog.
 * All DAOs obtain connections through this class so that
 * connection details live in exactly one place.
 *
 * Primary: MySQL 8.x (Course Standard via schema.sql)
 * Fallback: SQLite devlog.db (Local zero-config dev runner)
 */
public class DBConnection {

    // MySQL connection settings per syllabus
    private static final String MYSQL_URL =
        "jdbc:mysql://localhost:3306/devlog?useSSL=false&serverTimezone=UTC&allowPublicKeyRetrieval=true";
    private static final String MYSQL_USER = "root";
    private static final String MYSQL_PASS = "root";
    private static final String MYSQL_DRIVER = "com.mysql.cj.jdbc.Driver";

    // SQLite fallback settings
    private static final String SQLITE_DRIVER = "org.sqlite.JDBC";
    private static String sqliteDbPath = null;
    private static boolean useSqliteFallback = false;

    static {
        // Check for sqlite file in known directories
        String[] candidatePaths = new String[] {
            System.getProperty("devlog.db.path"),
            System.getenv("DEVLOG_DB_PATH"),
            "c:/Users/Rajesh dhami D/Downloads/Devlog/project/devlog.db",
            (System.getProperty("catalina.base") != null) ? System.getProperty("catalina.base") + File.separator + "webapps" + File.separator + "devlog" + File.separator + "WEB-INF" + File.separator + "devlog.db" : null,
            "devlog.db",
            "project/devlog.db"
        };
        for (String p : candidatePaths) {
            if (p != null) {
                File candidate = new File(p);
                if (candidate.exists()) {
                    sqliteDbPath = candidate.getAbsolutePath();
                    break;
                }
            }
        }
        if (sqliteDbPath == null) {
            sqliteDbPath = new File("devlog.db").getAbsolutePath();
        }

        try {
            Class.forName(MYSQL_DRIVER);
        } catch (ClassNotFoundException ignored) {
            // MySQL driver not on classpath, fallback will be used
        }

        try {
            Class.forName(SQLITE_DRIVER);
        } catch (ClassNotFoundException ignored) {
        }
    }

    /**
     * Obtain a new JDBC connection.
     * Tries MySQL first. If MySQL is unavailable or offline, seamlessly
     * falls back to SQLite devlog.db so the app runs without external setup.
     */
    public static Connection getConnection() throws SQLException {
        if (!useSqliteFallback) {
            try {
                return DriverManager.getConnection(MYSQL_URL, MYSQL_USER, MYSQL_PASS);
            } catch (SQLException e) {
                // Switch to SQLite fallback for smooth local execution
                useSqliteFallback = true;
                System.out.println("[DBConnection] MySQL unavailable (" + e.getMessage() + "). Falling back to SQLite: " + sqliteDbPath);
            }
        }

        Connection conn = DriverManager.getConnection("jdbc:sqlite:" + sqliteDbPath);
        initSqliteTables(conn);
        return conn;
    }

    private static synchronized void initSqliteTables(Connection conn) {
        try (Statement stmt = conn.createStatement()) {
            stmt.execute("CREATE TABLE IF NOT EXISTS users (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "email TEXT UNIQUE NOT NULL, " +
                "password TEXT NOT NULL, " +
                "display_name TEXT, " +
                "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP, " +
                "last_login TIMESTAMP DEFAULT CURRENT_TIMESTAMP" +
                ")");

            stmt.execute("CREATE TABLE IF NOT EXISTS sessions (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "user_id INTEGER NOT NULL, " +
                "source TEXT NOT NULL, " +
                "topic_tags TEXT, " +
                "session_date TEXT NOT NULL, " +
                "minutes_spent INTEGER DEFAULT 0, " +
                "problems_solved INTEGER DEFAULT 0, " +
                "easy_count INTEGER DEFAULT 0, " +
                "medium_count INTEGER DEFAULT 0, " +
                "hard_count INTEGER DEFAULT 0, " +
                "notes TEXT, " +
                "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP" +
                ")");

            stmt.execute("CREATE TABLE IF NOT EXISTS platform_links (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "user_id INTEGER NOT NULL, " +
                "platform TEXT NOT NULL, " +
                "handle TEXT NOT NULL, " +
                "last_synced_solved_count INTEGER DEFAULT 0, " +
                "last_synced_easy INTEGER DEFAULT 0, " +
                "last_synced_medium INTEGER DEFAULT 0, " +
                "last_synced_hard INTEGER DEFAULT 0, " +
                "sync_status TEXT DEFAULT 'idle', " +
                "last_synced_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP" +
                ")");
        } catch (SQLException e) {
            System.err.println("[DBConnection] SQLite table init warning: " + e.getMessage());
        }
    }
}
