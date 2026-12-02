import java.io.*;
import java.nio.ByteBuffer;
import java.nio.charset.*;
import java.nio.file.*;

public class Encoding {
	public static void main(String[] args) throws Exception {
		Path dir = Files.createTempDirectory("java-encoding-");
		Path gbk = dir.resolve("gbk.txt");
		Path utf8 = dir.resolve("utf8.txt");
		Charset sourceCharset = Charset.forName("GBK");
		Files.write(gbk, "你好".getBytes(sourceCharset));
		try (Reader in = new InputStreamReader(Files.newInputStream(gbk), sourceCharset);
			Writer out = new OutputStreamWriter(Files.newOutputStream(utf8), StandardCharsets.UTF_8)) {
			char[] buffer = new char[16];
			int count;
			while ((count = in.read(buffer)) != -1) out.write(buffer, 0, count);
		}
		System.out.println("text=" + Files.readString(utf8, StandardCharsets.UTF_8));
		System.out.println("bytes=" + Files.size(gbk) + "->" + Files.size(utf8));
		try {
			StandardCharsets.UTF_8.newDecoder().onMalformedInput(CodingErrorAction.REPORT)
				.decode(ByteBuffer.wrap(new byte[]{(byte) 0xC3, 0x28}));
		} catch (CharacterCodingException ex) {
			System.out.println("invalid=rejected");
		}
		ByteArrayOutputStream bytes = new ByteArrayOutputStream();
		try (PrintStream log = new PrintStream(bytes, true, StandardCharsets.UTF_8)) {
			log.println("saved");
			if (log.checkError()) throw new IOException("print failed");
		}
		System.out.println("log=" + bytes.toString(StandardCharsets.UTF_8).strip());
		Files.delete(utf8);
		Files.delete(gbk);
		Files.delete(dir);
	}
}
