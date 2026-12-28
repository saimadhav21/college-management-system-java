package Models;
public record Staff(String id, String name, String branch, String designation, boolean active,
                    long basicCents, String password) {
    @Override public String toString() { return id + " - " + name; }
}
