// Full example: a small report about the JVM this program runs in: version,
// collectors, memory, class loaders and classpath. The same facts the JDK
// tools show from the outside, read from the inside through the standard API.
//   java -cp out JvmReport
//   java -Xmx256m -XX:+UseSerialGC -cp out JvmReport
import java.lang.management.GarbageCollectorMXBean;
import java.lang.management.ManagementFactory;
import java.lang.management.MemoryPoolMXBean;
import java.util.ArrayList;
import java.util.List;

public class JvmReport {
    static final long MB = 1024 * 1024;

    public static void main(String[] args) {
        section("Runtime");
        line("Java version", System.getProperty("java.version"));
        line("vendor", System.getProperty("java.vendor"));
        line("VM", System.getProperty("java.vm.name"));
        line("CPUs available", Runtime.getRuntime().availableProcessors());
        line("JVM flags given", ManagementFactory.getRuntimeMXBean().getInputArguments());

        section("Garbage collectors");
        for (GarbageCollectorMXBean gc : ManagementFactory.getGarbageCollectorMXBeans()) {
            line(gc.getName(), gc.getCollectionCount() + " collections so far");
        }

        section("Memory");
        Runtime rt = Runtime.getRuntime();
        line("heap max", rt.maxMemory() / MB + " MB  (the -Xmx limit)");
        line("heap total", rt.totalMemory() / MB + " MB  (committed: claimed from the OS so far)");
        line("heap free", rt.freeMemory() / MB + " MB  (unused part of total)");
        for (MemoryPoolMXBean pool : ManagementFactory.getMemoryPoolMXBeans()) {
            if (pool.getName().equals("Metaspace")) {
                line("metaspace used", pool.getUsage().getUsed() / 1024 + " KB  (class metadata, not heap)");
            }
        }

        section("Class loaders");
        List<String> chain = new ArrayList<>();
        for (ClassLoader l = JvmReport.class.getClassLoader(); l != null; l = l.getParent()) {
            chain.add(l.getName());
        }
        chain.add("bootstrap");
        line("JvmReport loaded by", String.join(" -> ", chain));
        line("String loaded by", String.class.getClassLoader() + "  (null means bootstrap)");

        section("Classpath");
        String sep = System.getProperty("path.separator");
        line("separator", "\"" + sep + "\"");
        for (String entry : System.getProperty("java.class.path").split(sep)) {
            line("entry", entry);
        }
    }

    static void section(String title) {
        System.out.println("== " + title);
    }

    static void line(String label, Object value) {
        System.out.printf("  %-20s %s%n", label, value);
    }
}
