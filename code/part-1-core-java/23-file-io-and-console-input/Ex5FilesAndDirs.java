// Exercise 5: working with files and folders, and what goes wrong.
// Uses a fixed folder "ex5-sandbox" under the working directory so the error
// messages show short relative paths. The folder is deleted at the end.
import java.io.File;
import java.io.IOException;
import java.nio.file.DirectoryNotEmptyException;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Comparator;
import java.util.stream.Stream;

public class Ex5FilesAndDirs {
    // IOException is checked. Without "throws IOException" on main (or a
    // try/catch), a call like this does not compile:
    //     String text = Files.readString(Path.of("a.txt"));
    // error: unreported exception IOException; must be caught or declared to be thrown
    public static void main(String[] args) throws IOException {
        Path box = Path.of("ex5-sandbox");
        deleteTree(box);                                   // leftovers from a crashed run
        try {
            demo(box);
        } finally {
            deleteTree(box);
        }
        System.out.println("sandbox exists after cleanup? " + Files.exists(box));
    }

    static void demo(Path box) throws IOException {
        // create nested folders in one call; no error if they already exist
        Path docs = Files.createDirectories(box.resolve("docs/2026"));
        Files.createDirectories(docs);
        System.out.println("created " + docs + ", isDirectory " + Files.isDirectory(docs));

        Path a = Files.writeString(box.resolve("a.txt"), "alpha\n");
        System.out.println("exists(a.txt) " + Files.exists(a) + ", exists(zzz.txt) "
                + Files.exists(box.resolve("zzz.txt")));

        // copy: fails if the target exists, unless REPLACE_EXISTING
        Path b = Files.copy(a, box.resolve("b.txt"));
        try {
            Files.copy(a, b);
        } catch (FileAlreadyExistsException e) {
            System.out.println("copy onto b.txt -> " + e);
        }
        Files.copy(a, b, StandardCopyOption.REPLACE_EXISTING);
        System.out.println("copy with REPLACE_EXISTING ok");

        // move doubles as rename
        Path moved = Files.move(b, docs.resolve("b-moved.txt"));
        System.out.println("moved to " + moved + ", b.txt still there? " + Files.exists(b));

        // listing: Files.list is one level, Files.walk goes all the way down.
        // Both return a Stream that holds the folder open, and the order is not
        // guaranteed, so close it and sort.
        try (Stream<Path> top = Files.list(box)) {
            System.out.println("list: " + top.sorted().toList());
        }
        try (Stream<Path> all = Files.walk(box)) {
            System.out.println("walk:");
            all.sorted().forEach(p -> System.out.println("  " + p
                    + (Files.isDirectory(p) ? "/" : "")));
        }
        try (Stream<Path> txt = Files.walk(box)) {
            System.out.println(".txt files: " + txt
                    .filter(p -> p.getFileName().toString().endsWith(".txt"))
                    .map(Path::getFileName)
                    .sorted()
                    .toList());
        }

        // the three exceptions that show up most; the message is the path
        try {
            Files.readString(box.resolve("missing.txt"));
        } catch (NoSuchFileException e) {
            System.out.println("readString(missing.txt) -> " + e);
        }
        try {
            Files.delete(box.resolve("missing.txt"));
        } catch (NoSuchFileException e) {
            System.out.println("delete(missing.txt) -> " + e);
        }
        System.out.println("deleteIfExists(missing.txt) = " + Files.deleteIfExists(box.resolve("missing.txt")));
        try {
            Files.delete(docs);
        } catch (DirectoryNotEmptyException e) {
            System.out.println("delete(docs/2026) -> " + e);
        }
        try {
            Files.createDirectory(docs);                       // singular: must not exist
        } catch (FileAlreadyExistsException e) {
            System.out.println("createDirectory(docs/2026) -> " + e);
        }

        // the legacy java.io.File: reports failure with false instead of an exception
        File old = new File("ex5-sandbox/missing.txt");
        System.out.println("File.exists() = " + old.exists() + ", File.delete() = " + old.delete());
        Path converted = old.toPath();                         // File -> Path
        File back = converted.toFile();                        // Path -> File
        System.out.println("toPath() = " + converted + ", toFile() = " + back);
    }

    // delete a folder and everything in it; deepest paths first
    static void deleteTree(Path root) throws IOException {
        if (!Files.exists(root)) {
            return;
        }
        try (Stream<Path> paths = Files.walk(root)) {
            for (Path p : paths.sorted(Comparator.reverseOrder()).toList()) {
                Files.delete(p);
            }
        }
    }
}
