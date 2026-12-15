package lk.ijse.nnmotorsmanagementsystem.util;

public final class SessionContext {

    private static SessionContext current;

    private final int userId;
    private final String username;
    private final String displayName;
    private final String role;

    private SessionContext(int userId, String username, String displayName, String role) {
        this.userId = userId;
        this.username = username;
        this.displayName = displayName;
        this.role = role;
    }

    public static void start(int userId, String username, String displayName, String role) {
        current = new SessionContext(userId, username, displayName, role);
    }

    public static SessionContext current() {
        if (current == null) {
            throw new IllegalStateException("No authenticated user session is active.");
        }
        return current;
    }

    public static void clear() {
        current = null;
    }

    public int getUserId() {
        return userId;
    }

    public String getUsername() {
        return username;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getRole() {
        return role;
    }
}
