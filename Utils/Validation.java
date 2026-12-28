package Utils;
import Models.*;
import java.math.*;

public final class Validation {
    private Validation() {}
    public static void require(boolean ok,String msg) { if(!ok) throw new IllegalArgumentException(msg); }

    public static String field(String v,String label) {
        require(v!=null && !v.isBlank() && v.length()<=100 && v.chars().noneMatch(Character::isISOControl),
            label+" must contain 1-100 non-control characters.");
        return v.trim();
    }

    public static String id(String v) {
        v=field(v,"ID"); require(v.matches("[A-Za-z0-9_-]{1,30}"),"ID must use 1-30 letters, digits, _ or -.");
        return v;
    }

    public static long money(String text) {
        try {
            long cents=new BigDecimal(text.trim()).setScale(2,RoundingMode.UNNECESSARY).movePointRight(2).longValueExact();
            require(cents>=0 && cents<=1_000_000_000_000L,"Amount must be between 0 and 10 billion.");
            return cents;
        } catch(ArithmeticException|NumberFormatException e) { throw new IllegalArgumentException("Enter a valid amount with at most two decimal places."); }
    }

    public static String format(long cents) { return BigDecimal.valueOf(cents,2).toPlainString(); }

    public static long percent(long cents,int rate) {
        return BigDecimal.valueOf(cents).multiply(BigDecimal.valueOf(rate))
            .divide(BigDecimal.valueOf(100),0,RoundingMode.HALF_UP).longValueExact();
    }
}
