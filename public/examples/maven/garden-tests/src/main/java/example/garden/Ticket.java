package example.garden;

public class Ticket {
    public static int total(int count) {
        if (count < 0) throw new IllegalArgumentException("negative count");
        return Math.multiplyExact(count, 20);
    }
}
