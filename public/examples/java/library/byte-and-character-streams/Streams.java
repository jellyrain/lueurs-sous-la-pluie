import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.Arrays;

public class Streams {
	public static void main(String[] args) throws Exception {
		Path dir = Files.createTempDirectory("java-streams-");
		Path source = dir.resolve("source.bin");
		Path target = dir.resolve("copy.bin");
		Files.write(source, new byte[]{0, 1, 2, (byte) 255, 3});
		try (InputStream in = new BufferedInputStream(Files.newInputStream(source));
			OutputStream out = new BufferedOutputStream(Files.newOutputStream(target))) {
			byte[] block = new byte[2];
			int count;
			while ((count = in.read(block)) != -1) out.write(block, 0, count);
		}
		System.out.println("same=" + Arrays.equals(Files.readAllBytes(source), Files.readAllBytes(target)));
		Path text = dir.resolve("notes.txt");
		try (BufferedWriter out = Files.newBufferedWriter(text, StandardCharsets.UTF_8)) {
			out.write("雨");
			out.newLine();
			out.write("sun");
		}
		try (BufferedReader in = Files.newBufferedReader(text, StandardCharsets.UTF_8)) {
			String line;
			while ((line = in.readLine()) != null) System.out.println("line=" + line);
		}
		for (Path p : new Path[]{text, target, source, dir}) Files.delete(p);
	}
}
