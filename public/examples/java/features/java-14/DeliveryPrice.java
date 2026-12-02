import java.util.Locale;

public class DeliveryPrice {
    static int price(String size) {
        return switch (size.toLowerCase(Locale.ROOT)) {
            case "pickup" -> 0;
            case "standard", "small" -> 5;
            case "express" -> {
                int handling = 2;
                yield 10 + handling;
            }
            default -> throw new IllegalArgumentException("unknown size");
        };
    }

    public static void main(String[] args) {
        System.out.println(price("STANDARD"));
        System.out.println(price("pickup"));
        try {
            price("oversized");
        } catch (IllegalArgumentException exception) {
            System.out.println(exception.getMessage());
        }
    }
}
