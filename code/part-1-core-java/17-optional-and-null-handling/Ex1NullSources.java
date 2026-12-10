// Exercise 1: where nulls come from (unset fields, Map.get, methods that
// return null) and the helpful NullPointerException message for a chained call.
import java.util.HashMap;
import java.util.Map;

class Ex1Settings {
    String theme;                       // never set: defaults to null
    int fontSize;                       // never set: defaults to 0
}

record Ex1Address(String city) {}

record Ex1Customer(String name, Ex1Address address) {}

public class Ex1NullSources {
    static Ex1Customer findCustomer(String name) {
        if (name.equals("Ada")) {
            return new Ex1Customer("Ada", new Ex1Address("London"));
        }
        return null;                    // "not found", signalled with null
    }

    public static void main(String[] args) {
        Ex1Settings settings = new Ex1Settings();
        System.out.println("unset field:   theme = " + settings.theme + ", fontSize = " + settings.fontSize);

        Map<String, String> capitals = new HashMap<>();
        capitals.put("France", "Paris");
        System.out.println("missing key:   get(\"Peru\") = " + capitals.get("Peru"));
        System.out.println("not found:     findCustomer(\"Bob\") = " + findCustomer("Bob"));

        // Printing null is harmless. Calling a method on it is not.
        try {
            System.out.println(capitals.get("Peru").toUpperCase());
        } catch (NullPointerException e) {
            System.out.println(e.getMessage());
        }
        try {
            System.out.println(findCustomer("Bob").name());
        } catch (NullPointerException e) {
            System.out.println(e.getMessage());
        }

        Ex1Customer linus = new Ex1Customer("Linus", null);      // no address on file
        System.out.println(findCustomer("Ada").address().city().length());
        System.out.println(linus.address().city().length());     // throws, uncaught
    }
}
