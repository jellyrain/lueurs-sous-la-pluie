import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

public class InventorySnapshot {
    public static void main(String[] args) {
        var draft = new ArrayList<String>();
        draft.add("tea");
        draft.add("cake");
        var confirmed = List.copyOf(draft);
        draft.add("milk");
        System.out.println(confirmed);
        System.out.println(draft);

        var labels = confirmed.stream()
                .map(name -> name.toUpperCase(Locale.ROOT))
                .collect(Collectors.toUnmodifiableList());
        System.out.println(labels);
    }
}
