import java.util.function.Function;
import java.util.function.Supplier;

public class LambdaPatterns {
    static <T> T[] createArray(Function<Integer, T[]> factory, int requested) {
        if (requested < 1 || requested > (1 << 30)) {
            throw new IllegalArgumentException("unsupported length");
        }
        int size = 1;
        while (size < requested) {
            size <<= 1;
        }
        return factory.apply(size);
    }

    public static void main(String[] args) {
        Supplier<StringBuilder> builder = StringBuilder::new;
        String[] array = createArray(String[]::new, 10);
        System.out.println(array.length);
        System.out.println(builder.get().append("ready"));
    }
}
