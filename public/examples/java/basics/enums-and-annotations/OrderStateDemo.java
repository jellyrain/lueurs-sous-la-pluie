import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

public class OrderStateDemo {
    interface Transition { State next(); }

    enum State implements Transition {
        NEW("N") { public State next() { return PAID; } },
        PAID("P") { public State next() { return SENT; } },
        SENT("S") { public State next() { return SENT; } };

        private final String code;
        private State(String code) { this.code = code; }
        String code() { return code; }
    }

    @Retention(RetentionPolicy.RUNTIME)
    @Target(ElementType.METHOD)
    @interface Label { String value(); }

    @Label("dispatch")
    public static void dispatch() { }

    public static void main(String[] args) throws ReflectiveOperationException {
        for (State state : State.values()) {
            System.out.println(state.name() + " -> " + state.next().name());
        }
        System.out.println("code=" + State.PAID.code());
        System.out.println("parsed=" + State.valueOf("PAID"));
        Label label = OrderStateDemo.class.getMethod("dispatch").getAnnotation(Label.class);
        System.out.println("label=" + label.value());
    }
}
