import java.util.Scanner;

public class TicketCounter {
    public static void main(String[] args) {
        int total = 0;
        try (Scanner input = new Scanner("3 12 20 17 -1 99")) {
            while (input.hasNextInt()) {
                int age = input.nextInt();
                if (age < 0) {
                    break;
                }
                if (age < 6) {
                    continue;
                }
                int group = age < 18 ? 1 : 2;
                int price = switch (group) {
                    case 1 -> 20;
                    case 2 -> 40;
                    default -> throw new IllegalArgumentException("unknown group");
                };
                total += price;
                System.out.println("age=" + age + ", price=" + price);
            }
        }
        String name = "Mio";
        boolean eligible = name != null && !name.isEmpty() && total >= 60;
        int flags = 0b1010;
        System.out.println("total=" + total);
        System.out.println("eligible=" + eligible);
        System.out.println("readFlag=" + ((flags & 0b0010) != 0));
    }
}
