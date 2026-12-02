import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class GenericBoxes {
    interface Source<T> { T get(); }

    static final class Box<T> implements Source<T> {
        private final T value;
        Box(T value) { this.value = value; }
        @Override public T get() { return value; }
    }

    static <T> T first(List<T> values) {
        if (values.isEmpty()) { throw new IllegalArgumentException("empty values"); }
        return values.get(0);
    }

    static double sum(List<? extends Number> values) {
        double total = 0;
        for (Number value : values) { total += value.doubleValue(); }
        return total;
    }

    static <T> void copy(List<? extends T> source, List<? super T> target) {
        for (T value : source) { target.add(value); }
    }

    static <T extends Number & Comparable<T>> T larger(T left, T right) {
        return left.compareTo(right) >= 0 ? left : right;
    }

    public static void main(String[] args) {
        Box<String> text = new Box<>("rain");
        Box<Integer> number = new Box<>(1);
        List<Integer> source = Arrays.asList(1, 2, 3);
        List<Number> target = new ArrayList<>();
        copy(source, target);
        System.out.println("first=" + first(Arrays.asList(text.get(), "sun")));
        System.out.println("total=" + sum(source));
        System.out.println("copied=" + target);
        System.out.println("larger=" + larger(2, 4));
        System.out.println("sameRuntimeClass=" + (text.getClass() == number.getClass()));
    }
}
