// Exercise 5: `var` infers a type ONCE; it never changes.
//
// Broken version:
//     var price = 9.99;
//     price = "cheap";
// javac says:
//     error: incompatible types: String cannot be converted to double
public class Ex5VarFixedType {
    public static void main(String[] args) {
        var count = 10;       // int
        var total = 10L;      // long
        var price = 9.99;     // double

        // Box each into an Object to ask "what are you really?"
        System.out.println("count is " + ((Object) count).getClass().getSimpleName());
        System.out.println("total is " + ((Object) total).getClass().getSimpleName());
        System.out.println("price is " + ((Object) price).getClass().getSimpleName());

        count = 20;           // OK: same type
        price = 5;            // OK: int widens to double
        System.out.println("count = " + count + ", price = " + price);
    }
}
