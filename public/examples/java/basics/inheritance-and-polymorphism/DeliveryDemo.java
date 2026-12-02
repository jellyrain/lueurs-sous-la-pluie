import java.util.Objects;

public class DeliveryDemo {
    static class Delivery {
        String label = "base";
        private final int distance;
        Delivery(int distance) { this.distance = distance; }
        String description() { return ":" + distance; }
        static String kind() { return "base"; }
        @Override public boolean equals(Object other) {
            if (other == null || getClass() != other.getClass()) { return false; }
            return distance == ((Delivery) other).distance;
        }
        @Override public int hashCode() { return Objects.hash(getClass(), distance); }
    }

    static final class BikeDelivery extends Delivery {
        String label = "bike";
        BikeDelivery(int distance) { super(distance); }
        @Override String description() { return "bike" + super.description(); }
        String basket() { return "flowers"; }
    }

    static final class WalkDelivery extends Delivery {
        WalkDelivery(int distance) { super(distance); }
        @Override String description() { return "walk" + super.description(); }
    }

    public static void main(String[] args) {
        Delivery selected = new BikeDelivery(5);
        Delivery[] deliveries = {selected, new WalkDelivery(2)};
        for (Delivery delivery : deliveries) {
            System.out.println(delivery.description());
        }
        System.out.println("field=" + selected.label);
        System.out.println("kind=" + Delivery.kind());
        if (selected instanceof BikeDelivery bike) {
            System.out.println("basket=" + bike.basket());
        }
        System.out.println("same=" + selected.equals(new BikeDelivery(5)));
    }
}
