import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.*;

public class Udp {
	public static void main(String[] args) throws Exception {
		InetAddress loopback = InetAddress.getLoopbackAddress();
		ExecutorService worker = Executors.newSingleThreadExecutor();
		try (DatagramSocket server = new DatagramSocket(0, loopback);
			DatagramSocket client = new DatagramSocket(0, loopback)) {
			server.setSoTimeout(3000); client.setSoTimeout(3000);
			Future<?> served = worker.submit(() -> {
				try {
					DatagramPacket incoming = new DatagramPacket(new byte[256], 256);
					server.receive(incoming);
					String request = new String(incoming.getData(), incoming.getOffset(), incoming.getLength(), StandardCharsets.UTF_8);
					byte[] response = ("ack:" + request).getBytes(StandardCharsets.UTF_8);
					server.send(new DatagramPacket(response, response.length, incoming.getAddress(), incoming.getPort()));
				} catch (IOException ex) { throw new UncheckedIOException(ex); }
			});
			client.connect(loopback, server.getLocalPort());
			byte[] request = "雨".getBytes(StandardCharsets.UTF_8);
			client.send(new DatagramPacket(request, request.length));
			DatagramPacket reply = new DatagramPacket(new byte[256], 256);
			client.receive(reply);
			System.out.println(new String(reply.getData(), reply.getOffset(), reply.getLength(), StandardCharsets.UTF_8));
			served.get(5, TimeUnit.SECONDS);
			client.setSoTimeout(100);
			try { reply.setLength(reply.getData().length); client.receive(reply); }
			catch (SocketTimeoutException ex) { System.out.println("timeout"); }
		} finally {
			worker.shutdownNow();
			if (!worker.awaitTermination(5, TimeUnit.SECONDS)) throw new IllegalStateException("worker alive");
		}
		System.out.println("closed");
	}
}
