public class InitializationDemo {
    static int trace(String message) {
        System.out.println(message);
        return 0;
    }

    static class Parent {
        static { trace("parent static"); }
        int parentValue = trace("parent field");
        { trace("parent block"); }
        Parent() { trace("parent constructor"); }
    }

    static class Ticket extends Parent {
        static int count;
        static { trace("child static"); }
        int value = trace("child field");
        final int id;
        { trace("child block"); }
        Ticket() {
            id = ++count;
            trace("child constructor");
        }
    }

    public static void main(String[] args) {
        Ticket first = new Ticket();
        Ticket second = new Ticket();
        System.out.println("ids=" + first.id + "," + second.id);
        System.out.println("count=" + Ticket.count);
    }
}
