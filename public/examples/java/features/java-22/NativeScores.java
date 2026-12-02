import java.lang.foreign.Arena;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.ValueLayout;

public class NativeScores {
    public static void main(String[] args) {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment scores = arena.allocate(ValueLayout.JAVA_INT, 3);
            scores.setAtIndex(ValueLayout.JAVA_INT, 0, 10);
            scores.setAtIndex(ValueLayout.JAVA_INT, 1, 20);
            scores.setAtIndex(ValueLayout.JAVA_INT, 2, 30);
            int total = 0;
            for (int index = 0; index < 3; index++) {
                total += scores.getAtIndex(ValueLayout.JAVA_INT, index);
            }
            System.out.println(total);
            System.out.println(scores.getAtIndex(ValueLayout.JAVA_INT, 1));
        }
    }
}
