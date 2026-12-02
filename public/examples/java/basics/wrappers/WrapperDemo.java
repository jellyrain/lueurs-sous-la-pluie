import java.util.Objects;

public class WrapperDemo {
    public static void main(String[] args) {
        Integer quantity = Integer.valueOf("12");
        Integer missing = null;
        int safe = missing == null ? 0 : missing.intValue();
        Integer left = Integer.valueOf(128);
        Integer right = Integer.valueOf(128);
        System.out.println("quantity=" + quantity);
        System.out.println("missing=" + safe);
        System.out.println("equalValue=" + Objects.equals(left, right));
        System.out.println("sameSmall=" + (Integer.valueOf(12) == Integer.valueOf(12)));
        System.out.println("hex=" + Integer.toHexString(255));
        System.out.println("fromHex=" + Integer.parseInt("ff", 16));
        System.out.println("upper=" + Character.toUpperCase('a'));
        try {
            Integer.parseInt("12x");
        } catch (NumberFormatException e) {
            System.out.println("invalid=12x");
        }
        System.out.println("enabled=" + Boolean.parseBoolean("yes"));
    }
}
