import java.util.concurrent.CountDownLatch;

public class Tasks {
	static final class NamedTask extends Thread {
		NamedTask() { super("platform"); }
		@Override public void run() { System.out.println(getName() + ":done"); }
	}
	public static void main(String[] args) throws InterruptedException {
		Thread first = new NamedTask();
		System.out.println(first.getState());
		first.start();
		first.join();
		System.out.println(first.getState());
		Runnable work = () -> System.out.println(Thread.currentThread().getName() + ":done");
		Thread second = Thread.ofVirtual().name("virtual").unstarted(work);
		second.start();
		second.join();
		CountDownLatch entered = new CountDownLatch(1);
		Thread sleeper = new Thread(() -> {
			entered.countDown();
			try {
				Thread.sleep(60_000);
			} catch (InterruptedException ex) {
				Thread.currentThread().interrupt();
				System.out.println("cancelled");
			}
		}, "sleeper");
		sleeper.start();
		entered.await();
		sleeper.interrupt();
		sleeper.join();
		System.out.println("alive=" + sleeper.isAlive());
	}
}
