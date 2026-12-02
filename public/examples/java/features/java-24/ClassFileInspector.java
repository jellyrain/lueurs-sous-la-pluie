import java.lang.classfile.ClassFile;
import java.nio.file.Files;
import java.nio.file.Path;

public class ClassFileInspector {
    public static void main(String[] args) throws Exception {
        var model = ClassFile.of().parse(
                Files.readAllBytes(Path.of("ClassFileInspector.class")));
        System.out.println(model.thisClass().asInternalName());
        model.methods().stream()
                .filter(method -> method.methodName().equalsString("main"))
                .forEach(method -> System.out.println(method.methodName().stringValue()));
    }
}
