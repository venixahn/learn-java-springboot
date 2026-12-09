// Exercise 5: reading annotations through reflection. A tiny "column
// mapper" that turns an object into text the way Jackson or Hibernate
// would: by looking at the annotations on its fields.
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import java.lang.reflect.Field;
import java.util.Arrays;
import java.util.Comparator;

@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.TYPE)
@interface Ex5Table {
    String value();
}

@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.FIELD)
@interface Ex5Column {
    String name() default "";               // "" means: use the field name
}

@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.FIELD)
@interface Ex5Skip {
}

@Retention(RetentionPolicy.CLASS)           // kept in the .class file, not at run time
@Target(ElementType.FIELD)
@interface Ex5BuildOnly {
}

@Ex5Table("customers")
class Ex5Customer {
    @Ex5Column(name = "customer_id") int id = 7;
    @Ex5Column String email = "ada@example.org";
    @Ex5Skip @Ex5Column String password = "hunter2";
    @Ex5BuildOnly @Ex5Column String city = "London";
    String notMapped = "ignored";

    @Override
    public String toString() { return "customer " + id; }
}

public class Ex5ReadingAnnotations {
    static String toRow(Object obj) throws IllegalAccessException {
        Class<?> type = obj.getClass();
        Ex5Table table = type.getAnnotation(Ex5Table.class);       // null if absent
        String tableName = table != null ? table.value() : type.getSimpleName();

        StringBuilder sb = new StringBuilder(tableName + ":");
        Field[] fields = type.getDeclaredFields();
        Arrays.sort(fields, Comparator.comparing(Field::getName));
        for (Field f : fields) {
            Ex5Column col = f.getAnnotation(Ex5Column.class);
            if (col == null || f.isAnnotationPresent(Ex5Skip.class)) {
                continue;
            }
            String column = col.name().isEmpty() ? f.getName() : col.name();
            f.setAccessible(true);
            sb.append(" ").append(column).append("=").append(f.get(obj));
        }
        return sb.toString();
    }

    public static void main(String[] args) throws ReflectiveOperationException {
        System.out.println(toRow(new Ex5Customer()));

        Field city = Ex5Customer.class.getDeclaredField("city");
        System.out.println("annotations on city: " + Arrays.toString(city.getAnnotations()));
        System.out.println("@Ex5BuildOnly visible? " + city.isAnnotationPresent(Ex5BuildOnly.class));

        Field id = Ex5Customer.class.getDeclaredField("id");
        Ex5Column col = id.getAnnotation(Ex5Column.class);
        System.out.println("annotation object: " + col);
        System.out.println("its type: " + col.annotationType().getSimpleName() + ", name() = " + col.name());

        // The JDK's own @Deprecated has RUNTIME retention, so it is readable too
        System.out.println("Thread.stop deprecated? "
                + Thread.class.getMethod("stop").isAnnotationPresent(Deprecated.class));
        System.out.println("annotations on Ex5Customer.toString: "
                + Ex5Customer.class.getMethod("toString").getAnnotations().length
                + " (@Override has SOURCE retention)");
    }
}
