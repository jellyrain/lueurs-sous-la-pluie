import java.util.*;

public class Ordering {
	public record Parcel(String name, int weight) {}
	public static void main(String[] args) {
		List<String> names = List.of("pear", "apple", "pear", "tea");
		System.out.println("unique=" + new HashSet<>(names).size());
		System.out.println("arrival=" + new LinkedHashSet<>(names));
		System.out.println("sorted=" + new TreeSet<>(names));
		Comparator<Parcel> byWeight = Comparator.comparingInt(Parcel::weight)
			.thenComparing(Parcel::name);
		Set<Parcel> parcels = new TreeSet<>(byWeight);
		parcels.add(new Parcel("tea", 200));
		parcels.add(new Parcel("rice", 200));
		parcels.add(new Parcel("tea", 200));
		System.out.println("parcels=" + parcels);
		List<Integer> scores = new ArrayList<>(List.of(3, 1, 2, 1));
		Collections.sort(scores);
		System.out.println("max=" + Collections.max(scores));
		Collections.reverse(scores);
		Collections.swap(scores, 0, 1);
		Collections.replaceAll(scores, 1, 9);
		System.out.println("scores=" + scores);
		List<Integer> target = new ArrayList<>(Collections.nCopies(scores.size(), 0));
		Collections.copy(target, scores);
		System.out.println("copy=" + target);
	}
}
