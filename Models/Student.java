package Models;

public record Student(String id, String firstName, String lastName, String branch,
                      int year, String contact, String password) {
    public String fullName() { return firstName + " " + lastName; }
    @Override public String toString() { return id + " - " + fullName(); }
}
