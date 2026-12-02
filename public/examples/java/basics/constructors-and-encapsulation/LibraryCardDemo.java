import java.util.Objects;

public class LibraryCardDemo {
    static final class LibraryCard {
        private final String owner;
        private int remaining;

        LibraryCard(String owner) {
            this(owner, 3);
        }

        LibraryCard(String owner, int remaining) {
            String cleaned = Objects.requireNonNull(owner, "owner").trim();
            if (cleaned.isEmpty()) {
                throw new IllegalArgumentException("empty owner");
            }
            if (remaining < 0) {
                throw new IllegalArgumentException("negative balance");
            }
            this.owner = cleaned;
            this.remaining = remaining;
        }

        void use() {
            if (remaining == 0) {
                throw new IllegalStateException("no visits left");
            }
            remaining--;
        }

        String getOwner() { return owner; }
        int getRemaining() { return remaining; }
    }

    public static void main(String[] args) {
        LibraryCard card = new LibraryCard(" Mio ");
        card.use();
        System.out.println(card.getOwner() + ":" + card.getRemaining());
        try {
            new LibraryCard("Mio", -1);
        } catch (IllegalArgumentException e) {
            System.out.println("rejected=" + e.getMessage());
        }
    }
}
