// Exercise 2: the three built-in class loaders, and classes being loaded
// lazily: a class is loaded and initialized the first time it is used.
// Run with -Xlog:class+load to see every class the JVM loads:
//   java -Xlog:class+load -cp out Ex2ClassLoading | grep -E "Ex2|step"
public class Ex2ClassLoading {
    static class Ex2Lazy {
        static {
            System.out.println("  (Ex2Lazy static initializer runs)");
        }
        static String hello() {
            return "hello from Ex2Lazy";
        }
    }

    static String loaderName(Class<?> c) {
        ClassLoader loader = c.getClassLoader();
        return loader == null ? "bootstrap (null)" : loader.getName();
    }

    public static void main(String[] args) {
        System.out.println("String               -> " + loaderName(String.class));
        System.out.println("java.sql.Date        -> " + loaderName(java.sql.Date.class));
        System.out.println("Ex2ClassLoading      -> " + loaderName(Ex2ClassLoading.class));

        System.out.println("chain, starting at the application loader:");
        ClassLoader loader = ClassLoader.getSystemClassLoader();
        while (loader != null) {
            System.out.println("  " + loader.getName() + "  (" + loader.getClass().getSimpleName() + ")");
            loader = loader.getParent();
        }
        System.out.println("  bootstrap  (built into the JVM, shown as null)");

        System.out.println("step 1: main is running, Ex2Lazy not used yet");
        System.out.println("step 2: " + Ex2Lazy.hello());
        System.out.println("step 3: " + Ex2Lazy.hello() + " (no second initialization)");

        try {
            Class.forName("com.example.DoesNotExist");
        } catch (ClassNotFoundException e) {
            System.out.println("Class.forName -> " + e);
        }
    }
}
