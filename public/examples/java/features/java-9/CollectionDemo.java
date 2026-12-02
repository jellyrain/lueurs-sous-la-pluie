import java.util.List;
import java.util.Map;
import java.util.TreeMap;

public class CollectionDemo {
    public static void main(String[] args) {
        List<String> menu = List.of("tea", "cake");
        Map<String, Integer> prices = Map.of("tea", 1, "cake", 2);
        System.out.println(menu);
        System.out.println(new TreeMap<>(prices));
        try {
            List.of("tea", null);
        } catch (NullPointerException exception) {
            System.out.println("List.of rejects null");
        }
        try {
            menu.add("milk");
        } catch (UnsupportedOperationException exception) {
            System.out.println("List.of is unmodifiable");
        }
    }
}
