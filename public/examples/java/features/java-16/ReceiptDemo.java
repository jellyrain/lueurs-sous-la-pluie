import java.util.List;

public class ReceiptDemo {
    record Receipt(String item, int quantity) {
        Receipt {
            if (item == null || item.isBlank() || quantity <= 0) {
                throw new IllegalArgumentException("invalid receipt");
            }
        }
    }

    static String describe(Object value) {
        if (value instanceof Receipt receipt) {
            return receipt.item() + ":" + receipt.quantity();
        }
        return "not a receipt";
    }

    public static void main(String[] args) {
        Receipt receipt = new Receipt("tea", 2);
        System.out.println(receipt);
        System.out.println(receipt.equals(new Receipt("tea", 2)));
        System.out.println(describe(receipt));
        List<String> names = List.of(receipt, new Receipt("cake", 1))
                .stream().map(Receipt::item).toList();
        System.out.println(names);
    }
}
