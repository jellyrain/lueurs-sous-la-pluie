import java.util.Arrays;

public class WeeklyRain {
    public static void main(String[] args) {
        int[] rain = {0, 5, 8, 0, 2, 9, 3};
        int total = 0;
        for (int amount : rain) {
            total += amount;
        }
        int[] sorted = Arrays.copyOf(rain, rain.length);
        Arrays.sort(sorted);
        int missing = Arrays.binarySearch(sorted, 6);
        int[][] groups = {{1, 2}, {3}};
        int[] rebuilt = new int[rain.length];
        System.arraycopy(rain, 0, rebuilt, 0, rain.length);
        System.out.println("total=" + total);
        System.out.println("original=" + Arrays.toString(rain));
        System.out.println("sorted=" + Arrays.toString(sorted));
        System.out.println("fiveAt=" + Arrays.binarySearch(sorted, 5));
        System.out.println("missingInsertion=" + (-missing - 1));
        System.out.println("same=" + Arrays.equals(rain, rebuilt));
        System.out.println("matrix=" + Arrays.deepToString(groups));
        System.out.println("extended=" + Arrays.toString(Arrays.copyOf(rain, 9)));
    }
}
