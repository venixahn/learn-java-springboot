// Exercise 3: the classpath is a search list. The JVM looks through its entries
// in order and loads the FIRST Ex3Greeting.class it finds. The program prints
// the classpath it was given and where Ex3Greeting actually came from.
// The notes show the setup commands (a jar in out/lib, a folder without Ex3Greeting).
import java.nio.file.Path;

public class Ex3Classpath {
    public static void main(String[] args) throws Exception {
        System.out.println("classpath: " + System.getProperty("java.class.path"));
        System.out.println(Ex3Greeting.text());   // the first use loads Ex3Greeting

        // Where was the class file found? Shown relative to the current folder.
        Path from = Path.of(Ex3Greeting.class.getProtectionDomain().getCodeSource().getLocation().toURI());
        Path here = Path.of("").toAbsolutePath();
        String where = here.relativize(from).toString();
        System.out.println("loaded from: " + (where.isEmpty() ? "." : where));
    }
}
