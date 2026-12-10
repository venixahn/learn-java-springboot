// Exercise 6: try-with-resources closes every resource automatically,
// in reverse order of opening, even when the body throws. If close() itself
// throws while another exception is already on its way, the close() exception
// is attached to the first one as "suppressed" instead of replacing it.
class Ex6Resource implements AutoCloseable {
    private final String name;
    private final boolean failOnClose;

    Ex6Resource(String name, boolean failOnClose) {
        this.name = name;
        this.failOnClose = failOnClose;
        System.out.println("  open " + name);
    }

    void use() {
        System.out.println("  use " + name);
    }

    @Override
    public void close() {
        System.out.println("  close " + name);
        if (failOnClose) {
            throw new IllegalStateException("close of " + name + " failed");
        }
    }
}

public class Ex6TryWithResources {
    public static void main(String[] args) {
        System.out.println("1) two resources, no error:");
        try (Ex6Resource a = new Ex6Resource("A", false);
             Ex6Resource b = new Ex6Resource("B", false)) {
            a.use();
            b.use();
        }

        System.out.println("2) the body throws:");
        try (Ex6Resource a = new Ex6Resource("A", false)) {
            a.use();
            throw new IllegalArgumentException("body failed");
        } catch (IllegalArgumentException e) {
            System.out.println("  catch: " + e.getMessage() + " (A is already closed)");
        } finally {
            System.out.println("  finally");
        }

        System.out.println("3) the body throws and close() throws too:");
        try (Ex6Resource c = new Ex6Resource("C", true)) {
            c.use();
            throw new IllegalArgumentException("body failed");
        } catch (RuntimeException e) {
            System.out.println("  catch: " + e.getMessage());
            for (Throwable s : e.getSuppressed()) {
                System.out.println("  suppressed: " + s.getMessage());
            }
        }
    }
}
