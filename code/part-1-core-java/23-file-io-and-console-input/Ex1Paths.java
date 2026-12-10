// Exercise 1: Path basics. A Path is just a name; creating one never touches
// the disk. Relative paths are resolved against the working directory, i.e.
// the folder `java` was launched from, not the folder the .class file is in.
import java.nio.file.Files;
import java.nio.file.Path;

public class Ex1Paths {
    public static void main(String[] args) {
        Path rel = Path.of("orders.csv");
        Path abs = Path.of("/home/ada/notes/todo.txt");
        System.out.println("rel = " + rel + ", isAbsolute " + rel.isAbsolute());
        System.out.println("abs = " + abs + ", isAbsolute " + abs.isAbsolute());

        // the parts of a path
        System.out.println("getFileName  = " + abs.getFileName());
        System.out.println("getParent    = " + abs.getParent());
        System.out.println("getRoot      = " + abs.getRoot());
        System.out.println("getNameCount = " + abs.getNameCount() + ", getName(0) = " + abs.getName(0));
        System.out.println("rel.getParent = " + rel.getParent());

        // building paths: Path.of with several parts, resolve, resolveSibling
        Path dir = Path.of("data", "2026", "reports");
        System.out.println("Path.of(\"data\", \"2026\", \"reports\") = " + dir);
        System.out.println("dir.resolve(\"may.txt\")        = " + dir.resolve("may.txt"));
        System.out.println("dir.resolve(\"/etc/hosts\")     = " + dir.resolve("/etc/hosts"));
        System.out.println("abs.resolveSibling(\"done.txt\") = " + abs.resolveSibling("done.txt"));

        // normalize removes "." and ".." purely by text
        Path messy = Path.of("data/./2026/../2025/report.txt");
        System.out.println("messy           = " + messy);
        System.out.println("messy.normalize = " + messy.normalize());
        System.out.println("relativize      = " + Path.of("/home/ada").relativize(abs));

        // where does "orders.csv" actually point? It depends on the working directory.
        Path cwd = Path.of("").toAbsolutePath();
        System.out.println("working dir ends in: " + cwd.getFileName());
        System.out.println("orders.csv exists here? " + Files.exists(rel));
    }
}
