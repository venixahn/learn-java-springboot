// Exercise 3: @Deprecated, @SuppressWarnings and @SafeVarargs, the three
// built-ins that are about compiler WARNINGS (not errors).
import java.util.ArrayList;
import java.util.List;

class Ex3OldApi {
    /** @deprecated since 2.0; use {@link #total(int...)} instead. */
    @Deprecated(since = "2.0")
    static int sum(int a, int b) {
        return a + b;
    }

    /** @deprecated will be removed; use {@link #total(int...)} instead. */
    @Deprecated(since = "2.0", forRemoval = true)
    static int add(int a, int b) {
        return a + b;
    }

    static int total(int... values) {
        int t = 0;
        for (int v : values) t += v;
        return t;
    }
}

public class Ex3Deprecation {

    // With the three @SuppressWarnings/@SafeVarargs lines in this file blanked
    // out, a plain `javac -d out Ex3Deprecation.java` prints only the removal
    // warning in full; the rest is summed up in notes:
    //
    // Ex3Deprecation.java:49: warning: [removal] add(int,int) in Ex3OldApi has been deprecated and marked for removal
    //         int b = Ex3OldApi.add(1, 2);
    //                          ^
    // Note: Ex3Deprecation.java uses or overrides a deprecated API.
    // Note: Recompile with -Xlint:deprecation for details.
    // Note: Ex3Deprecation.java uses unchecked or unsafe operations.
    // Note: Recompile with -Xlint:unchecked for details.
    // 1 warning
    //
    // With -Xlint:deprecation, the plain @Deprecated call is reported too:
    //
    // Ex3Deprecation.java:48: warning: [deprecation] sum(int,int) in Ex3OldApi has been deprecated
    //         int a = Ex3OldApi.sum(1, 2);
    //                          ^
    @SuppressWarnings({"deprecation", "removal"})
    static void callOldApi() {
        int a = Ex3OldApi.sum(1, 2);
        int b = Ex3OldApi.add(1, 2);
        System.out.println("old sum = " + a + ", old add = " + b
                + ", new total = " + Ex3OldApi.total(1, 2));
    }

    // A generic varargs parameter is really an array of a generic type, which
    // Java can't check fully. @SafeVarargs promises that this method only
    // reads the array, which silences the warnings. Without it (and without the
    // local @SuppressWarnings in main), -Xlint:unchecked shows:
    //
    // Ex3Deprecation.java:73: warning: [unchecked] Possible heap pollution from parameterized vararg type List<? extends T>
    //     static <T> List<T> merge(List<? extends T>... lists) {
    //                                                   ^
    //   where T is a type-variable:
    //     T extends Object declared in method <T>merge(List<? extends T>...)
    // Ex3Deprecation.java:87: warning: [unchecked] unchecked cast
    //         List<String> names = (List<String>) fromSomewhere;
    //                                             ^
    //   required: List<String>
    //   found:    Object
    // Ex3Deprecation.java:90: warning: [unchecked] unchecked generic array creation for varargs parameter of type List<? extends String>[]
    //         System.out.println("merged = " + merge(List.of("a", "b"), List.of("c")));
    //                                               ^
    @SafeVarargs
    static <T> List<T> merge(List<? extends T>... lists) {
        List<T> result = new ArrayList<>();
        for (List<? extends T> list : lists) {
            result.addAll(list);
        }
        return result;
    }

    public static void main(String[] args) throws Exception {
        callOldApi();

        // @SuppressWarnings on a single local variable: the narrowest scope.
        Object fromSomewhere = List.of("Ada", "Linus");
        @SuppressWarnings("unchecked")
        List<String> names = (List<String>) fromSomewhere;
        System.out.println("names = " + names);

        System.out.println("merged = " + merge(List.of("a", "b"), List.of("c")));

        // @Deprecated has RUNTIME retention, so it is still there when the program runs.
        Deprecated d = Ex3OldApi.class.getDeclaredMethod("add", int.class, int.class)
                .getAnnotation(Deprecated.class);
        System.out.println(d);
        System.out.println("since = " + d.since() + ", forRemoval = " + d.forRemoval());
        System.out.println("total() deprecated? "
                + Ex3OldApi.class.getDeclaredMethod("total", int[].class)
                        .isAnnotationPresent(Deprecated.class));
    }
}
