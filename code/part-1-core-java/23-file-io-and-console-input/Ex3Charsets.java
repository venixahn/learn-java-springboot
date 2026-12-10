// Exercise 3: text vs bytes. A file holds bytes; a charset turns characters
// into bytes and back. The Files methods use UTF-8 unless told otherwise, and
// since JDK 18 (JEP 400) the platform default charset is UTF-8 too.
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;

public class Ex3Charsets {
    public static void main(String[] args) throws IOException {
        String text = "A中";
        System.out.println("\"" + text + "\" length() = " + text.length());
        System.out.println("UTF-8 bytes:      " + Arrays.toString(text.getBytes(StandardCharsets.UTF_8)));
        System.out.println("UTF-16BE bytes:   " + Arrays.toString(text.getBytes(StandardCharsets.UTF_16BE)));
        System.out.println("ISO-8859-1 bytes: " + Arrays.toString(text.getBytes(StandardCharsets.ISO_8859_1)));
        System.out.println("default charset:  " + Charset.defaultCharset());

        Path tmp = Files.createTempDirectory("ex3-");
        try {
            Path file = tmp.resolve("hello.txt");
            Files.writeString(file, text);                       // UTF-8
            System.out.println("file size: " + Files.size(file) + " bytes");
            System.out.println("raw bytes: " + Arrays.toString(Files.readAllBytes(file)));
            System.out.println("read as UTF-8:      " + Files.readString(file));
            System.out.println("read as ISO-8859-1: "
                    + Files.readString(file, StandardCharsets.ISO_8859_1).length() + " chars, "
                    + Files.readString(file, StandardCharsets.ISO_8859_1).codePoints()
                            .mapToObj(c -> String.format("U+%04X", c)).toList());
            try {
                Files.readString(file, StandardCharsets.US_ASCII);
            } catch (IOException e) {
                System.out.println("read as US-ASCII -> " + e);
            }

            // an explicit charset is written into the call
            Path latin = tmp.resolve("latin.txt");
            Files.writeString(latin, "café", StandardCharsets.ISO_8859_1);
            System.out.println("café in ISO-8859-1: " + Files.size(latin) + " bytes, back: "
                    + Files.readString(latin, StandardCharsets.ISO_8859_1));

            // the legacy FileWriter/FileReader use the default charset (UTF-8 here),
            // and have constructors that take a charset since Java 11
            Path legacy = tmp.resolve("legacy.txt");
            try (Writer w = new FileWriter(legacy.toFile(), StandardCharsets.UTF_8)) {
                w.write("茶");
            }
            try (Reader r = new FileReader(legacy.toFile())) {   // default charset
                System.out.println("FileReader read back: " + (char) r.read()
                        + " (" + Files.size(legacy) + " bytes on disk)");
            }
        } finally {
            try (var paths = Files.walk(tmp)) {
                for (Path p : paths.sorted(java.util.Comparator.reverseOrder()).toList()) {
                    Files.delete(p);
                }
            }
        }
    }
}
