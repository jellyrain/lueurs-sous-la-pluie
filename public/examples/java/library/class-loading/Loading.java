public class Loading {
	static class Parent {
		static final int CONSTANT = 7;
		static int count = initialize();
		static int initialize() { System.out.println("parent:init"); return 10; }
	}
	static class Child extends Parent {
		static { System.out.println("child:init"); }
	}
	public static void main(String[] args) throws Exception {
		Class<?> literal = Child.class;
		System.out.println("constant=" + Child.CONSTANT);
		Child[] array = new Child[2];
		System.out.println("array=" + array.length);
		Class<?> loaded = Class.forName("Loading$Child", false, Loading.class.getClassLoader());
		System.out.println("same=" + (literal == loaded));
		System.out.println("inherited=" + Child.count);
		Class.forName("Loading$Child");
		System.out.println("bootstrap=" + (String.class.getClassLoader() == null));
		System.out.println("application=" + (Loading.class.getClassLoader() == ClassLoader.getSystemClassLoader()));
		System.out.println("platform=" + (ClassLoader.getPlatformClassLoader() != null));
	}
}
