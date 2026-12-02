import java.io.*;

public class Serialization {
	static final class Save implements Serializable {
		private static final long serialVersionUID = 1L;
		static String game = "rain";
		String name;
		int level;
		transient String token;
		Save(String name, int level, String token) {
			this.name = name; this.level = level; this.token = token;
		}
	}
	public static void main(String[] args) throws Exception {
		ByteArrayOutputStream bytes = new ByteArrayOutputStream();
		try (ObjectOutputStream out = new ObjectOutputStream(bytes)) {
			out.writeObject(new Save("Lin", 3, "temporary"));
		}
		try (ObjectInputStream in = new ObjectInputStream(new ByteArrayInputStream(bytes.toByteArray()))) {
			in.setObjectInputFilter(ObjectInputFilter.Config.createFilter(
				"maxdepth=5;maxrefs=20;maxbytes=4096;Serialization$Save;!*"));
			Save restored = (Save) in.readObject();
			if (restored.level < 0) throw new InvalidObjectException("negative level");
			System.out.println(restored.name + ":" + restored.level + ":" + restored.token);
		}
		ByteArrayOutputStream raw = new ByteArrayOutputStream();
		try (DataOutputStream out = new DataOutputStream(raw)) {
			out.writeUTF("Lin"); out.writeInt(3); out.writeBoolean(true);
		}
		try (DataInputStream in = new DataInputStream(new ByteArrayInputStream(raw.toByteArray()))) {
			System.out.println(in.readUTF() + ":" + in.readInt() + ":" + in.readBoolean());
		}
	}
}
