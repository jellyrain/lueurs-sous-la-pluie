package example.garden;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class TicketTest {
    @Test void totalsThreeTickets() { assertEquals(60, Ticket.total(3)); }
    @Test void rejectsNegativeCount() {
        assertThrows(IllegalArgumentException.class, () -> Ticket.total(-1));
    }
}
