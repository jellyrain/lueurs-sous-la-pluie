import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.*;

public class Tcp {
	static String exchange(Socket socket, String message) throws IOException {
		socket.setSoTimeout(3000);
		BufferedWriter out = new BufferedWriter(new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8));
		BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
		out.write(message); out.write('\n'); out.flush();
		String response = in.readLine();
		if (response == null) throw new EOFException("missing response");
		return response;
	}
	public static void main(String[] args) throws Exception {
		InetAddress loopback = InetAddress.getLoopbackAddress();
		ExecutorService worker = Executors.newSingleThreadExecutor();
		try (ServerSocket server = new ServerSocket(0, 1, loopback)) {
			server.setSoTimeout(3000);
			Future<?> served = worker.submit(() -> {
				try (Socket peer = server.accept()) {
					peer.setSoTimeout(3000);
					BufferedReader in = new BufferedReader(new InputStreamReader(peer.getInputStream(), StandardCharsets.UTF_8));
					BufferedWriter out = new BufferedWriter(new OutputStreamWriter(peer.getOutputStream(), StandardCharsets.UTF_8));
					String request = in.readLine();
					if (request == null) throw new EOFException("missing request");
					out.write("ack:" + request + "\n"); out.flush();
				} catch (IOException ex) { throw new UncheckedIOException(ex); }
			});
			try (Socket client = new Socket()) {
				client.connect(new InetSocketAddress(loopback, server.getLocalPort()), 3000);
				System.out.println(exchange(client, "雨"));
				client.shutdownOutput();
			}
			served.get(5, TimeUnit.SECONDS);
		} finally {
			worker.shutdownNow();
			if (!worker.awaitTermination(5, TimeUnit.SECONDS)) throw new IllegalStateException("worker alive");
		}
		System.out.println("closed");
	}
}
