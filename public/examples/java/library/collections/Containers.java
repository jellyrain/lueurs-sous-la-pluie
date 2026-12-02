import java.util.*;

public class Containers {
	public static void main(String[] args) {
		Collection<String> bag = new ArrayList<>(List.of("tea", "rice", "tea"));
		System.out.println("count=" + Collections.frequency(bag, "tea"));
		bag.remove("tea");
		bag.addAll(List.of("milk", "rice"));
		bag.retainAll(Set.of("rice", "milk"));
		System.out.println("bag=" + bag);
		System.out.println("contains=" + bag.containsAll(List.of("rice", "milk")));
		String[] array = bag.toArray(String[]::new);
		System.out.println("array=" + Arrays.toString(array));
		Deque<String> queue = new ArrayDeque<>();
		queue.offerLast("order-1");
		queue.offerLast("order-2");
		System.out.println("queue=" + queue.pollFirst());
		queue.push("urgent");
		System.out.println("stack=" + queue.pop());
		System.out.println("left=" + queue);
		List<String> copy = List.copyOf(bag);
		bag.clear();
		System.out.println("snapshot=" + copy);
		System.out.println("empty=" + bag.isEmpty());
	}
}
