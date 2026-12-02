public class OrderValues {
    public static void main(String[] args) {
        final int unitPriceCents = 1325;
        int quantity = 3;
        long totalCents = (long) unitPriceCents * quantity;
        long orderId = 4_000_000_000L;
        boolean paid = false;
        String buyer = "Mio";
        byte narrowed = (byte) 130;
        System.out.println("totalCents=" + totalCents);
        System.out.println("orderId=" + orderId);
        System.out.println("paid=" + paid);
        System.out.println("buyer=" + buyer);
        System.out.println("narrowed=" + narrowed);
        System.out.println("tab=A\tB");
    }
}
