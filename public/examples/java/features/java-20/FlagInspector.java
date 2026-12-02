import java.lang.reflect.AccessFlag;
import java.util.Set;

public final class FlagInspector {
    public final int limit = 3;

    static String names(Set<AccessFlag> flags) {
        return flags.stream().map(Enum::name).sorted().toList().toString();
    }

    public static void main(String... args) throws Exception {
        var field = FlagInspector.class.getDeclaredField("limit");
        var method = FlagInspector.class.getDeclaredMethod("main", String[].class);
        System.out.println(names(field.accessFlags()));
        System.out.println(names(method.accessFlags()));
        System.out.println(method.accessFlags().contains(AccessFlag.VARARGS));
    }
}
