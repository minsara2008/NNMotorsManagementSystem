package lk.ijse.nnmotorsmanagementsystem.util;

import java.sql.SQLException;
import java.util.logging.Level;
import java.util.logging.Logger;

public final class DatabaseDiagnostics {

    private static final Logger LOGGER = Logger.getLogger(DatabaseDiagnostics.class.getName());

    private DatabaseDiagnostics() {
    }

    public static void logIfSQLException(String operation, Throwable failure) {
        Throwable cause = failure;
        while (cause != null) {
            if (cause instanceof SQLException sqlException) {
                LOGGER.log(Level.SEVERE,
                        "Database operation failed: " + operation + ": " + sqlException.getMessage(),
                        sqlException);
                return;
            }
            cause = cause.getCause();
        }
    }
}
