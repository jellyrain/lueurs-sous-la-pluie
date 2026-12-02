import java.text.NumberFormat;
import java.util.Locale;

public class CompactNumbers {
    public static void main(String[] args) {
        NumberFormat shortNumbers = NumberFormat.getCompactNumberInstance(
                Locale.US, NumberFormat.Style.SHORT);
        shortNumbers.setMaximumFractionDigits(0);
        System.out.println(shortNumbers.format(1_200));
        System.out.println(shortNumbers.format(12_000));
        System.out.println(shortNumbers.format(1_000_000));
        shortNumbers.setMaximumFractionDigits(1);
        System.out.println(shortNumbers.format(1_200));
    }
}
