// Exercise 2: small files in one call. writeString/readString,
// write/readAllLines, and StandardOpenOption to append or refuse to overwrite.
// Everything happens inside a fresh temporary directory that is deleted at the
// end; only paths relative to it are printed, so the output never changes.
import java.io.IOException;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.List;

public class Ex2SmallFiles {
    public static void main(String[] args) throws IOException {
        Path tmp = Files.createTempDirectory("ex2-");
        try {
            Path note = tmp.resolve("note.txt");

            Files.writeString(note, "first line\n");             // create or overwrite
            System.out.println("after writeString: " + show(Files.readString(note)));

            Files.writeString(note, "replaced\n");               // default: overwrite
            System.out.println("written again:     " + show(Files.readString(note)));

            Files.writeString(note, "appended\n", StandardOpenOption.APPEND);
            System.out.println("after APPEND:      " + show(Files.readString(note)));

            List<String> lines = Files.readAllLines(note);
            System.out.println("readAllLines:      " + lines + " (size " + lines.size() + ")");

            // write(path, lines) writes each element followed by a line separator
            Path list = tmp.resolve("shopping.txt");
            Files.write(list, List.of("milk", "eggs", "tea 茶"));
            System.out.println("shopping.txt:      " + Files.readAllLines(list));
            System.out.println("size in bytes:     " + Files.size(list));

            // CREATE + APPEND: create if missing, otherwise add to the end
            Path log = tmp.resolve("log.txt");
            for (String event : List.of("start", "work", "stop")) {
                Files.writeString(log, event + "\n",
                        StandardOpenOption.CREATE, StandardOpenOption.APPEND);
            }
            System.out.println("log.txt:           " + Files.readAllLines(log));

            // TRUNCATE_EXISTING empties the file first (this is what the default does too)
            Files.writeString(log, "reset\n", StandardOpenOption.WRITE,
                    StandardOpenOption.TRUNCATE_EXISTING);
            System.out.println("after TRUNCATE:    " + Files.readAllLines(log));

            // CREATE_NEW refuses to touch an existing file
            try {
                Files.writeString(note, "oops", StandardOpenOption.CREATE_NEW);
            } catch (FileAlreadyExistsException e) {
                System.out.println("CREATE_NEW on note.txt -> " + e.getClass().getSimpleName()
                        + ": " + tmp.relativize(Path.of(e.getFile())));
            }

            // APPEND without CREATE on a missing file
            try {
                Files.writeString(tmp.resolve("missing.txt"), "x", StandardOpenOption.APPEND);
            } catch (IOException e) {
                System.out.println("APPEND to missing.txt -> " + e.getClass().getSimpleName());
            }
        } finally {
            deleteAll(tmp);
        }
        System.out.println("temp dir deleted: " + !Files.exists(tmp));
    }

    // show line breaks as \n so they are visible in the output
    static String show(String s) {
        return "\"" + s.replace("\n", "\\n") + "\"";
    }

    static void deleteAll(Path dir) throws IOException {
        try (var paths = Files.walk(dir)) {
            for (Path p : paths.sorted(java.util.Comparator.reverseOrder()).toList()) {
                Files.delete(p);                       // children before parents
            }
        }
    }
}
