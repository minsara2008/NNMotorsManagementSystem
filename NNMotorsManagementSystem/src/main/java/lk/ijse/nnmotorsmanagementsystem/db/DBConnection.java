package lk.ijse.nnmotorsmanagementsystem.db;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Properties;

public class DBConnection {

    private static final String DEFAULT_HOST = "127.0.0.1";
    private static final String DEFAULT_DATABASE = "nn_motors_db";
    private static final String DEFAULT_USER = "nn_motors_app";
    private static final String DEFAULT_PASSWORD = "ijse@1234";
    private static final String[] CONFIG_FILES = {"db.properties", "config.properties"};

    public static Connection getConnection() throws SQLException {
        Properties fileProperties = loadDatabaseProperties();
        Setting hostSetting = setting("DB_HOST", DEFAULT_HOST, fileProperties);
        Setting databaseSetting = setting("DB_NAME", DEFAULT_DATABASE, fileProperties);
        Setting usernameSetting = setting("DB_USER", DEFAULT_USER, fileProperties);
        Setting passwordSetting = setting("DB_PASSWORD", DEFAULT_PASSWORD, fileProperties);
        if ("default".equals(passwordSetting.source())) {
            System.err.println("DB_PASSWORD is not configured; using the default database password.");
        }

        int port = 3306;
        String url = "jdbc:mysql://" + hostSetting.value() + ":" + port + "/" + databaseSetting.value()
                + "?serverTimezone=Asia/Colombo&useSSL=false&allowPublicKeyRetrieval=true";
        try {
            return DriverManager.getConnection(url, usernameSetting.value(), passwordSetting.value());
        } catch (SQLException e) {
            System.err.printf(
                    "Database connection failed: host=%s, port=%d, database=%s, user=%s "
                    + "(userSource=%s), passwordSource=%s: %s%n",
                    hostSetting.value(),
                    port,
                    databaseSetting.value(),
                    usernameSetting.value(),
                    usernameSetting.source(),
                    passwordSetting.source(),
                    e.getMessage());
            throw e;
        }
    }

    private static Setting setting(String name, String defaultValue, Properties fileProperties) {
        String value = nonBlank(System.getenv(name));
        if (value != null) {
            return new Setting(value, "environment");
        }
        value = nonBlank(System.getProperty(name));
        if (value != null) {
            return new Setting(value, "system property");
        }
        value = nonBlank(fileProperties.getProperty(name));
        if (value != null) {
            return new Setting(value, "properties file");
        }
        return new Setting(defaultValue, "default");
    }

    private static Properties loadDatabaseProperties() throws SQLException {
        Properties properties = new Properties();
        ClassLoader classLoader = DBConnection.class.getClassLoader();

        for (String fileName : CONFIG_FILES) {
            try (InputStream input = classLoader.getResourceAsStream(fileName)) {
                if (input != null) {
                    mergeProperties(properties, input);
                }
            } catch (IOException e) {
                throw new SQLException("Unable to read classpath database configuration: " + fileName, e);
            }
        }

        for (String fileName : CONFIG_FILES) {
            Path file = Paths.get(fileName);
            if (Files.isRegularFile(file)) {
                try (InputStream input = Files.newInputStream(file)) {
                    mergeProperties(properties, input);
                } catch (IOException e) {
                    throw new SQLException("Unable to read database configuration file: " + file.toAbsolutePath(), e);
                }
            }
        }
        return properties;
    }

    private static void mergeProperties(Properties properties, InputStream input) throws IOException {
        Properties fileProperties = new Properties();
        fileProperties.load(input);
        for (String name : fileProperties.stringPropertyNames()) {
            if (nonBlank(properties.getProperty(name)) == null) {
                String value = nonBlank(fileProperties.getProperty(name));
                if (value != null) {
                    properties.setProperty(name, value);
                }
            }
        }
    }

    private static String nonBlank(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }

    private record Setting(String value, String source) {
    }
}