import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.stream.Stream;

public class Paths {
	public static void main(String[] args) throws Exception {
		Path root = Files.createTempDirectory("java-paths-");
		Path folder = Files.createDirectories(root.resolve("notes/daily"));
		Path original = folder.resolve("rain.txt");
		Files.writeString(original, "rain\n", StandardCharsets.UTF_8);
		Path copy = Files.copy(original, folder.resolve("copy.txt"));
		Path moved = Files.move(copy, folder.resolve("archive.txt"));
		System.out.println("name=" + moved.getFileName());
		System.out.println("size=" + Files.size(moved));
		System.out.println("file=" + Files.isRegularFile(moved));
		try (Stream<Path> children = Files.list(folder)) {
			children.map(p -> p.getFileName().toString()).sorted().forEach(System.out::println);
		}
		System.out.println("text=" + Files.readString(moved).strip());
		Files.delete(moved);
		Files.delete(original);
		Files.delete(folder);
		Files.delete(folder.getParent());
		Files.delete(root);
		System.out.println("clean=" + Files.notExists(root));
	}
}
