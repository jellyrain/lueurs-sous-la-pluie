public class Coordination {
	static final class Slot {
		private Integer value;
		synchronized void put(int next) throws InterruptedException {
			while (value != null) wait();
			value = next;
			notifyAll();
		}
		synchronized int take() throws InterruptedException {
			while (value == null) wait();
			int result = value;
			value = null;
			notifyAll();
			return result;
		}
	}
	public static void main(String[] args) throws InterruptedException {
		Slot slot = new Slot();
		Thread producer = new Thread(() -> {
			try {
				for (int i = 1; i <= 3; i++) slot.put(i);
			} catch (InterruptedException ex) { Thread.currentThread().interrupt(); }
		});
		Thread consumer = new Thread(() -> {
			try {
				int total = 0;
				for (int i = 0; i < 3; i++) total += slot.take();
				System.out.println("sum=" + total);
			} catch (InterruptedException ex) { Thread.currentThread().interrupt(); }
		});
		producer.start(); consumer.start();
		producer.join(); consumer.join();
		System.out.println("done");
	}
}
