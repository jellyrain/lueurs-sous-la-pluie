import java.nio.charset.StandardCharsets;
import java.util.Locale;

public class TextReceipt {
    public static void main(String[] args) {
        String raw = "  Tea,Cake  ";
        String cleaned = raw.strip().toLowerCase(Locale.ROOT);
        String copy = new String(cleaned.toCharArray());
        String[] items = cleaned.split(",", -1);
        StringBuilder receipt = new StringBuilder("[");
        for (int i = 0; i < items.length; i++) {
            if (i > 0) { receipt.append(','); }
            receipt.append(items[i]);
        }
        receipt.append(']');
        byte[] bytes = cleaned.getBytes(StandardCharsets.UTF_8);
        String restored = new String(bytes, StandardCharsets.UTF_8);
        String weather = "雨🌧";
        System.out.println("same=" + cleaned.equals(copy));
        System.out.println("items=" + String.join("|", items));
        System.out.println("receipt=" + receipt);
        System.out.println("literal=" + cleaned.replace(",", "+"));
        System.out.println("regex=" + "tea   cake".replaceAll("\\s+", "-"));
        System.out.println("roundTrip=" + cleaned.equals(restored));
        System.out.println("length=" + weather.length());
        System.out.println("codePoints=" + weather.codePointCount(0, weather.length()));
        System.out.println("emptyTail=" + "tea,cake,".split(",", -1).length);
    }
}
