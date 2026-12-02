import java.io.*;
import java.util.*;

public class Maps {
	public record Item(String code) {}
	public static void main(String[] args) throws IOException {
		Map<Item, Integer> stock = new LinkedHashMap<>();
		for (String code : List.of("tea", "rice", "tea")) {
			stock.merge(new Item(code), 1, Integer::sum);
		}
		System.out.println("tea=" + stock.get(new Item("tea")));
		System.out.println("previous=" + stock.put(new Item("rice"), 8));
		for (Map.Entry<Item, Integer> e : stock.entrySet()) {
			System.out.println(e.getKey().code() + "=" + e.getValue());
		}
		Set<Item> keys = stock.keySet();
		keys.remove(new Item("rice"));
		System.out.println("keys=" + stock.size());
		Map<String, List<String>> index = new TreeMap<>();
		index.computeIfAbsent("drink", k -> new ArrayList<>()).add("tea");
		System.out.println("index=" + index);
		Properties settings = new Properties();
		settings.load(new StringReader("theme=rain\nsize=12\n"));
		System.out.println("theme=" + settings.getProperty("theme", "light"));
	}
}
