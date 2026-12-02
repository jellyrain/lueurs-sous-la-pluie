import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.TreeMap;

public class StockCount {
    public static void main(String[] args) {
        List<String> deliveries = List.of("tea", "cake", "tea");
        HashMap<String, Integer> counts = HashMap.newHashMap(deliveries.size());
        HashSet<String> kinds = HashSet.newHashSet(deliveries.size());
        for (String item : deliveries) {
            counts.merge(item, 1, Integer::sum);
            kinds.add(item);
        }
        System.out.println(new TreeMap<>(counts));
        System.out.println(kinds.size());
    }
}
