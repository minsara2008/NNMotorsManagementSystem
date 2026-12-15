package lk.ijse.nnmotorsmanagementsystem.model;

public final class UserAccount {

    private final int userId;
    private final String username;
    private final String passwordHash;
    private final String displayName;
    private final String role;

    public UserAccount(int userId, String username, String passwordHash, String displayName, String role) {
        this.userId = userId;
        this.username = username;
        this.passwordHash = passwordHash;
        this.displayName = displayName;
        this.role = role;
    }

    public int getUserId() { return userId; }
    public String getUsername() { return username; }
    public String getPasswordHash() { return passwordHash; }
    public String getDisplayName() { return displayName; }
    public String getRole() { return role; }
}
