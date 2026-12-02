import java.lang.reflect.*;
import java.util.Arrays;

public class Reflection {
	public static class Lamp {
		private String color;
		public Lamp(String color) { this.color = color; }
		public String label(String prefix) { return prefix + color; }
		public void fail() { throw new IllegalStateException("bulb broken"); }
	}
	public static void main(String[] args) throws Exception {
		Class<?> type = Class.forName("Reflection$Lamp");
		System.out.println("same=" + (type == Lamp.class));
		System.out.println("parent=" + type.getSuperclass().getSimpleName());
		System.out.println("modifiers=" + Modifier.toString(type.getModifiers()));
		System.out.println("fields=" + Arrays.toString(Arrays.stream(type.getDeclaredFields()).map(Field::getName).sorted().toArray()));
		Constructor<?> constructor = type.getConstructor(String.class);
		Object lamp = constructor.newInstance("blue");
		Field color = type.getDeclaredField("color");
		if (!color.trySetAccessible()) throw new IllegalAccessException("color inaccessible");
		color.set(lamp, "gold");
		Method label = type.getMethod("label", String.class);
		System.out.println(label.invoke(lamp, "lamp:"));
		try { type.getMethod("fail").invoke(lamp); }
		catch (InvocationTargetException ex) { System.out.println("cause=" + ex.getCause().getMessage()); }
		System.out.println("primitive=" + int.class.isPrimitive());
	}
}
