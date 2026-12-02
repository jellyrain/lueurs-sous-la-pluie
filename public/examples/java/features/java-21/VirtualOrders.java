import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

public class VirtualOrders {
    record Order(String item, int quantity) {}

    static String label(Object value) {
        return switch (value) {
            case Order(String item, int quantity) -> item + " x " + quantity;
            case null -> "missing";
            default -> "unsupported";
        };
    }

    public static void main(String[] args) throws Exception {
        try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
            System.out.println(executor.submit(
                    () -> Thread.currentThread().isVirtual()).get());
            List<Future<String>> tasks = new ArrayList<>();
            for (int id = 1; id <= 3; id++) {
                int number = id;
                tasks.add(executor.submit(() -> {
                    Thread.sleep(10);
                    return "order-" + number;
                }));
            }
            List<String> results = new ArrayList<>();
            for (Future<String> task : tasks) {
                results.add(task.get());
            }
            System.out.println(results);
        }
        var queue = new LinkedHashSet<String>();
        queue.addFirst("first");
        queue.addLast("last");
        System.out.println(queue);
        System.out.println(label(new Order("tea", 2)));
    }
}
