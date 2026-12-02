import java.util.*;

public class Lists {
	public static void main(String[] args) {
		List<String> tasks = new ArrayList<>(List.of("read", "done", "write", "done"));
		tasks.add(1, "review");
		tasks.set(0, "plan");
		for (Iterator<String> it = tasks.iterator(); it.hasNext();) {
			if (it.next().equals("done")) it.remove();
		}
		System.out.println(tasks);
		ListIterator<String> edit = tasks.listIterator();
		while (edit.hasNext()) {
			if (edit.next().equals("review")) edit.add("test");
		}
		System.out.println(tasks);
		while (edit.hasPrevious()) System.out.print(edit.previous() + " ");
		System.out.println();
		List<String> firstTwo = new ArrayList<>(tasks.subList(0, 2));
		tasks.removeIf(s -> s.equals("plan"));
		System.out.println("copy=" + firstTwo);
		List<Integer> numbers = new ArrayList<>(List.of(1, 2, 1));
		numbers.remove(Integer.valueOf(1));
		System.out.println("numbers=" + numbers);
	}
}
