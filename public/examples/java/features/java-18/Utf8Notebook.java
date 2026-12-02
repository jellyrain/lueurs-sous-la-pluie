import java.io.BufferedReader;
import java.io.FileReader;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

public class Utf8Notebook {
    public static void main(String[] args) throws Exception {
        var note = Files.createTempFile("utf8-note-", ".txt");
        try {
            Files.writeString(note, "\u96e8\u540e\u5496\u5561",
                    StandardCharsets.UTF_8);
            System.out.println(Charset.defaultCharset().name());
            try (var reader = new BufferedReader(new FileReader(note.toFile()))) {
                System.out.println(reader.readLine());
            }
        } finally {
            Files.deleteIfExists(note);
        }
    }
}
