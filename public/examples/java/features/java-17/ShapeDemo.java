import java.util.Locale;
import java.util.random.RandomGeneratorFactory;

public class ShapeDemo {
    sealed interface Shape permits Circle, Rectangle {}

    record Circle(double radius) implements Shape {}
    record Rectangle(double width, double height) implements Shape {}

    static double area(Shape shape) {
        if (shape instanceof Circle circle) {
            return Math.PI * circle.radius() * circle.radius();
        }
        if (shape instanceof Rectangle rectangle) {
            return rectangle.width() * rectangle.height();
        }
        throw new IllegalArgumentException("unknown shape");
    }

    public static void main(String[] args) {
        System.out.printf(Locale.ROOT, "%.3f%n", area(new Circle(2)));
        System.out.printf(Locale.ROOT, "%.3f%n", area(new Rectangle(3, 4)));
        var random = RandomGeneratorFactory.of("L64X128MixRandom").create(42);
        System.out.println(random.ints(100, 0, 10)
                .allMatch(value -> value >= 0 && value < 10));
    }
}
