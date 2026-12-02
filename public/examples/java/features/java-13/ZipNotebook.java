import java.nio.charset.StandardCharsets;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

public class ZipNotebook {
    public static void main(String[] args) throws Exception {
        Path archive = Files.createTempFile("notebook-", ".zip");
        try {
            try (var output = new ZipOutputStream(Files.newOutputStream(archive))) {
                output.putNextEntry(new ZipEntry("notes/today.txt"));
                output.write("inside a zip".getBytes(StandardCharsets.UTF_8));
                output.closeEntry();
            }
            try (var zip = FileSystems.newFileSystem(archive)) {
                Path note = zip.getPath("/notes/today.txt");
                System.out.println(Files.readString(note, StandardCharsets.UTF_8));
            }
        } finally {
            Files.deleteIfExists(archive);
        }
    }
}
