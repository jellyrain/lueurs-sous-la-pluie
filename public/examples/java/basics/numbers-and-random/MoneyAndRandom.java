import java.math.BigDecimal;
import java.math.BigInteger;
import java.math.RoundingMode;
import java.util.Random;
import java.util.random.RandomGenerator;

public class MoneyAndRandom {
    public static void main(String[] args) {
        BigDecimal total = new BigDecimal("19.90").multiply(BigDecimal.valueOf(3));
        BigDecimal third = BigDecimal.ONE.divide(BigDecimal.valueOf(3), 2, RoundingMode.HALF_UP);
        BigDecimal left = new BigDecimal("2.0");
        BigDecimal right = new BigDecimal("2.00");
        BigInteger large = new BigInteger("123456789123456789123456789");
        RandomGenerator random = new Random(7);
        RandomGenerator repeated = new Random(7);
        int die = random.nextInt(1, 7);
        System.out.println("total=" + total.toPlainString());
        System.out.println("third=" + third.toPlainString());
        System.out.println("equalValue=" + (left.compareTo(right) == 0));
        System.out.println("equalRepresentation=" + left.equals(right));
        System.out.println("large=" + large.multiply(BigInteger.TEN));
        System.out.println("floor=" + Math.floor(-1.5));
        System.out.println("ceil=" + Math.ceil(-1.5));
        System.out.println("round=" + Math.round(-1.5));
        System.out.println("diceInRange=" + (die >= 1 && die <= 6));
        System.out.println("repeatable=" + (die == repeated.nextInt(1, 7)));
    }
}
