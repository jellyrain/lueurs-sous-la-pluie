public class NestedDemo {
    static class Hall {
        private final String name;
        Hall(String name) { this.name = name; }

        class Seat {
            static int created;
            private final String name;
            Seat(String name) { this.name = name; created++; }
            String label() { return Hall.this.name + ":" + this.name; }
        }

        String welcome(String visitor) {
            class Greeting {
                String text() { return "welcome:" + visitor; }
            }
            return new Greeting().text();
        }

        Runnable checker() {
            return new Runnable() {
                @Override public void run() {
                    System.out.println("checked=" + Hall.this.name);
                }
            };
        }
    }

    static final class Ticket {
        final int number;
        Ticket(int number) { this.number = number; }
    }

    public static void main(String[] args) {
        Hall hall = new Hall("Rain Hall");
        Hall.Seat seat = hall.new Seat("A3");
        System.out.println(seat.label());
        System.out.println("ticket=" + new Ticket(7).number);
        System.out.println(hall.welcome("Mio"));
        hall.checker().run();
        System.out.println("seats=" + Hall.Seat.created);
    }
}
