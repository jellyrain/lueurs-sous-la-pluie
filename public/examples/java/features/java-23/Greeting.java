/// A small greeting utility.
///
/// Usage:
///
/// - Pass a non-empty name to [#message(String)].
/// - Print the returned text.
public class Greeting {
    private Greeting() {}

    /// Creates a greeting for `name`.
    ///
    /// @param name the name to display
    /// @return a greeting without a trailing newline
    public static String message(String name) {
        return "Hello, " + name;
    }

    /// Runs the example.
    /// @param args unused command-line arguments
    public static void main(String[] args) {
        System.out.println(message("Java 23"));
    }
}
