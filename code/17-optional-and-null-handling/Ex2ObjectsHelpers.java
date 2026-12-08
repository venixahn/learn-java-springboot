// Exercise 2: null-safe helpers that need no Optional: Objects.requireNonNull
// (with and without a message), requireNonNullElse, Objects.equals,
// Objects.toString, "literal".equals(x) and Map.getOrDefault.
import java.util.Map;
import java.util.Objects;

public class Ex2ObjectsHelpers {
    public static void main(String[] args) {
        String nickname = null;

        try {
            Objects.requireNonNull(nickname);
        } catch (NullPointerException e) {
            System.out.println("requireNonNull(null)          -> " + e);
        }
        try {
            Objects.requireNonNull(nickname, "nickname must not be null");
        } catch (NullPointerException e) {
            System.out.println("requireNonNull(null, message) -> " + e);
        }
        System.out.println("requireNonNull(\"Ada\") returns " + Objects.requireNonNull("Ada"));

        System.out.println("requireNonNullElse(null, \"guest\") = " + Objects.requireNonNullElse(nickname, "guest"));
        System.out.println("requireNonNullElse(\"Ada\", \"guest\") = " + Objects.requireNonNullElse("Ada", "guest"));
        try {
            Objects.requireNonNullElse(nickname, null);
        } catch (NullPointerException e) {
            System.out.println("requireNonNullElse(null, null) -> " + e);
        }

        try {
            System.out.println(nickname.equals("Ada"));
        } catch (NullPointerException e) {
            System.out.println("nickname.equals(\"Ada\") -> NullPointerException");
        }
        System.out.println("\"Ada\".equals(nickname)       = " + "Ada".equals(nickname));
        System.out.println("Objects.equals(nickname, \"Ada\") = " + Objects.equals(nickname, "Ada"));
        System.out.println("Objects.equals(null, null)    = " + Objects.equals(null, null));

        System.out.println("String.valueOf(nickname)          = " + String.valueOf(nickname));
        System.out.println("Objects.toString(nickname, \"-\")   = " + Objects.toString(nickname, "-"));
        System.out.println("Objects.isNull / nonNull          = " + Objects.isNull(nickname) + " / " + Objects.nonNull(nickname));

        Map<String, Integer> stock = Map.of("apple", 5);
        System.out.println("stock.get(\"kiwi\")             = " + stock.get("kiwi"));
        System.out.println("stock.getOrDefault(\"kiwi\", 0) = " + stock.getOrDefault("kiwi", 0));
    }
}
