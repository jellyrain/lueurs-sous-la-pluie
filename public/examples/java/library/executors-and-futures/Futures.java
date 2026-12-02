import java.util.List;
import java.util.concurrent.*;

public class Futures {
	public static void main(String[] args) throws Exception {
		try (ExecutorService pool = Executors.newFixedThreadPool(2)) {
			List<Future<Integer>> results = pool.invokeAll(List.of(() -> 10, () -> 20));
			int total = 0;
			for (Future<Integer> result : results) total += result.get();
			System.out.println("total=" + total);
			Future<Integer> failed = pool.submit(() -> { throw new IllegalArgumentException("bad data"); });
			try { failed.get(); }
			catch (ExecutionException ex) { System.out.println("failure=" + ex.getCause().getMessage()); }
			CountDownLatch entered = new CountDownLatch(1);
			Future<?> waiting = pool.submit(() -> {
				entered.countDown();
				try { Thread.sleep(60_000); }
				catch (InterruptedException ex) { Thread.currentThread().interrupt(); }
			});
			entered.await();
			System.out.println("cancel=" + waiting.cancel(true));
		}
		try (ExecutorService virtual = Executors.newVirtualThreadPerTaskExecutor()) {
			Future<String> message = virtual.submit(() -> "virtual-result");
			System.out.println(message.get(2, TimeUnit.SECONDS));
		}
	}
}
