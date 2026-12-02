import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.function.Function;
import java.util.stream.Collectors;

public class OrderReport {
    @FunctionalInterface
    interface Calculator {
        int apply(int left, int right);
    }

    interface Greeter {
        default String hello(String name) {
            return "Hello, " + name;
        }
    }

    public static void main(String[] args) {
        List<String> names = Arrays.asList(" lin ", "mei", "li", "mei");
        List<String> customers = names.stream()
                .map(String::trim)
                .filter(name -> name.length() >= 3)
                .map(name -> name.toUpperCase(java.util.Locale.ROOT))
                .distinct()
                .sorted()
                .collect(Collectors.toList());
        System.out.println(customers);

        Function<Integer, String[]> arrayFactory = String[]::new;
        String[] labels = arrayFactory.apply(2);
        labels[0] = "paid";
        labels[1] = "new";
        System.out.println(Arrays.stream(labels)
                .map(String::length).collect(Collectors.toList()));

        int total = Arrays.asList(Arrays.asList(1, 2), Arrays.asList(3))
                .stream().flatMap(List::stream).mapToInt(Integer::intValue).sum();
        System.out.println(total);
        Calculator add = (left, right) -> left + right;
        System.out.println(add.apply(4, 6));

        String nickname = Optional.ofNullable((String) null)
                .map(String::trim).filter(name -> !name.isEmpty())
                .orElse("guest");
        Greeter greeter = new Greeter() {};
        System.out.println(greeter.hello(nickname));
        System.out.println(LocalDate.of(2026, 12, 2).plusDays(3));
        int answer = CompletableFuture.supplyAsync(() -> 21)
                .thenApply(value -> value * 2).join();
        System.out.println(answer);
    }
}
