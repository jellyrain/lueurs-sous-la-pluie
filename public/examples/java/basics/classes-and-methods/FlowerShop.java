public class FlowerShop {
    static class Order {
        String flower;
        int quantity;

        Order(String flower, int quantity) {
            this.flower = flower;
            this.quantity = quantity;
        }

        void add() { add(1); }
        void add(int amount) { quantity += amount; }
        String summary() { return flower + ":" + quantity; }
    }

    static void changeNumber(int number) { number = 100; }

    static void addOne(Order order) {
        order.add();
        order = new Order("Ignored", 100);
    }

    static int total(int... quantities) {
        int sum = 0;
        for (int quantity : quantities) { sum += quantity; }
        return sum;
    }

    static int factorial(int n) {
        if (n < 0 || n > 12) {
            throw new IllegalArgumentException("n must be between 0 and 12");
        }
        return n == 0 ? 1 : n * factorial(n - 1);
    }

    public static void main(String[] args) {
        Order first = new Order("Lily", 1);
        Order second = new Order("Rose", 2);
        first.add();
        addOne(first);
        for (Order order : new Order[]{first, second}) {
            System.out.println(order.summary());
        }
        int outside = 9;
        changeNumber(outside);
        System.out.println("outside=" + outside);
        System.out.println("varargs=" + total(1, 2, 3));
        System.out.println("factorial=" + factorial(5));
        System.out.println("args=" + args.length);
    }
}
