package Models;
import java.time.YearMonth;
public record Salary(long receiptId, String staffId, YearMonth month, long basicCents,
                     long hraCents, long taCents, long tdsCents, long lossCents,
                     long netCents, int lossDays) {}
