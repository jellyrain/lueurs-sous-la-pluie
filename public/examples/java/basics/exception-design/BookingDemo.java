public class BookingDemo {
    static final class SeatUnavailableException extends Exception {
        private static final long serialVersionUID = 1L;
        SeatUnavailableException(String message) { super(message); }
        SeatUnavailableException(String message, Throwable cause) { super(message, cause); }
    }

    static final class Booking {
        private int available;
        Booking(int available) {
            if (available < 0) { throw new IllegalArgumentException("negative capacity"); }
            this.available = available;
        }
        void reserve(int quantity) throws SeatUnavailableException {
            if (quantity <= 0) { throw new IllegalArgumentException("quantity must be positive"); }
            if (quantity > available) {
                throw new SeatUnavailableException("not enough seats");
            }
            available -= quantity;
        }
        int available() { return available; }
    }

    static int parseQuantity(String text) {
        try {
            return Integer.parseInt(text);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("quantity must be an integer", e);
        }
    }

    public static void main(String[] args) {
        Booking booking = new Booking(3);
        try {
            booking.reserve(2);
            System.out.println("booked=2");
            booking.reserve(3);
        } catch (SeatUnavailableException e) {
            System.out.println("failed=" + e.getMessage());
        }
        System.out.println("available=" + booking.available());
        try {
            parseQuantity("two");
        } catch (IllegalArgumentException e) {
            System.out.println("cause=" + e.getCause().getClass().getSimpleName());
        }
    }
}
