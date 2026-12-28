package Models;
import java.time.LocalDateTime;
public record Payment(long id, String studentId, Category category, long amountCents,
                      long remainingCents, LocalDateTime time) {}
