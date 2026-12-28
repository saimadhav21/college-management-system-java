package Models;
public record Marks(String studentId, int semester, String subject, int score) {
    public boolean backlog() { return score < 40; }
}
