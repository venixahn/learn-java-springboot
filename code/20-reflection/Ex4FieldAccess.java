// Exercise 4: reading and writing fields, opening private members of our
// own class with setAccessible(true), and hitting the wall of strong
// encapsulation when trying the same on a JDK class.
import java.lang.reflect.Field;
import java.lang.reflect.InaccessibleObjectException;
import java.lang.reflect.Method;

class Ex4Account {
    public String owner;
    private long balance;

    Ex4Account(String owner, long balance) { this.owner = owner; this.balance = balance; }

    private String secret() { return "PIN 1234"; }

    public String toString() { return owner + " has " + balance; }
}

public class Ex4FieldAccess {
    public static void main(String[] args) throws ReflectiveOperationException {
        Ex4Account acc = new Ex4Account("Ada", 100);

        // A public field: get and set work straight away
        Field owner = Ex4Account.class.getField("owner");
        System.out.println("owner.get(acc) = " + owner.get(acc));
        owner.set(acc, "Grace");
        System.out.println("after set: " + acc);

        // A private field: found by getDeclaredField, but locked
        Field balance = Ex4Account.class.getDeclaredField("balance");
        try {
            balance.get(acc);
        } catch (IllegalAccessException e) {
            System.out.println("balance.get -> " + e.getMessage());
        }

        balance.setAccessible(true);                  // switch off the access check
        System.out.println("balance.getLong(acc) = " + balance.getLong(acc));
        balance.setLong(acc, 1_000_000);
        System.out.println("after setLong: " + acc);

        Method secret = Ex4Account.class.getDeclaredMethod("secret");
        secret.setAccessible(true);
        System.out.println("secret() = " + secret.invoke(acc));

        // The same trick on a JDK class is refused
        Field value = String.class.getDeclaredField("value");
        System.out.println("found: " + value);
        System.out.println("trySetAccessible() = " + value.trySetAccessible());
        try {
            value.setAccessible(true);
            System.out.println("setAccessible(true) worked");
        } catch (InaccessibleObjectException e) {
            System.out.println("setAccessible(true) -> " + e);
        }
    }
}
