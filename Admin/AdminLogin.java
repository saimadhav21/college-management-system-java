package Admin;
import Database.DatabaseConnection;
public final class AdminLogin {
    private AdminLogin() {}
    public static boolean matches(DatabaseConnection db, String id, String password) {
        return db.state.adminId.equalsIgnoreCase(id) && db.state.adminPassword.equals(password);
    }
}
