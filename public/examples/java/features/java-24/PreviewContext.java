import java.lang.ScopedValue;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.StructuredTaskScope;

public class PreviewContext {
    private static final ScopedValue<String> REQUEST = ScopedValue.newInstance();

    public static void main(String[] args) {
        ScopedValue.where(REQUEST, "req-7").run(() -> {
            try (var scope = new StructuredTaskScope.ShutdownOnFailure()) {
                var item = scope.fork(() -> REQUEST.get() + ":tea");
                var count = scope.fork(() -> 2);
                scope.join().throwIfFailed();
                System.out.println(item.get() + " x " + count.get());
            } catch (InterruptedException exception) {
                Thread.currentThread().interrupt();
                throw new RuntimeException(exception);
            } catch (ExecutionException exception) {
                throw new RuntimeException(exception);
            }
        });
    }
}
