import com.example.ex6.Ex6NamedTool;

// Exercise 6: no package line, so this class is in the unnamed (default)
// package, like every class in lessons 01-17. Its file sits directly in src/.
public class Ex6DefaultPackage {
    public static String hello() {
        return "hello from the unnamed package";
    }

    public static void main(String[] args) {
        System.out.println(Ex6DefaultPackage.class.getName() + " in package \""
                + Ex6DefaultPackage.class.getPackageName() + "\"");
        System.out.println(Ex6NamedTool.describe());   // unnamed -> named: fine
        System.out.println(hello());
    }
}
