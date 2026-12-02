import java.util.List;
import java.util.stream.Gatherers;

public class WindowReport {
    public static void main(String[] args) {
        List<Integer> readings = List.of(2, 4, 6, 8, 10);
        var batches = readings.stream()
                .gather(Gatherers.windowFixed(3)).toList();
        System.out.println(batches);
        var totals = readings.stream()
                .gather(Gatherers.scan(() -> 0, Integer::sum)).toList();
        System.out.println(totals);
    }
}
