import java.io.BufferedReader;
import java.io.IOException;
import java.io.StringReader;
import java.io.UncheckedIOException;

public class ParseReadings {
    static final class FaultyResource implements AutoCloseable {
        @Override public void close() {
            throw new IllegalStateException("close failed");
        }
    }

    public static void main(String[] args) {
        int sum = 0;
        try (BufferedReader reader = new BufferedReader(new StringReader("12\nrain\n6\n"))) {
            String line;
            while ((line = reader.readLine()) != null) {
                try {
                    sum += Integer.parseInt(line);
                } catch (NumberFormatException e) {
                    System.out.println("invalid=" + line);
                }
            }
            System.out.println("sum=" + sum);
        } catch (IOException e) {
            throw new UncheckedIOException("cannot read readings", e);
        } finally {
            System.out.println("finished");
        }

        try (FaultyResource resource = new FaultyResource()) {
            throw new IllegalArgumentException("operation failed");
        } catch (RuntimeException e) {
            System.out.println("primary=" + e.getMessage());
            for (Throwable suppressed : e.getSuppressed()) {
                System.out.println("suppressed=" + suppressed.getMessage());
            }
        }
    }
}
