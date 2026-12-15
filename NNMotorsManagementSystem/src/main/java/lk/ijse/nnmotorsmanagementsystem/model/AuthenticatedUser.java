package lk.ijse.nnmotorsmanagementsystem.model;

public final class AuthenticatedUser {

    private final int userId;
    private final String username;
    private final String displayName;
    private final String role;

    public AuthenticatedUser(int userId, String username, String displayName, String role) {
        this.userId = userId;
        this.username = username;
        this.displayName = displayName;
        this.role = role;
    }

    public int getUserId() { return userId; }
    public String getUsername() { return username; }
    public String getDisplayName() { return displayName; }
    public String getRole() { return role; }
}
