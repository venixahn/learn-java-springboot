// Exercise 4: local classes are declared inside a method body. They can use
// the method's parameters and locals, but only effectively final ones, and they
// are visible only inside that block.
import java.util.ArrayList;
import java.util.List;

public class Ex4LocalClass {
    private final String unit = "kg";                   // a field: no capture rule

    List<String> labels(List<Integer> weights, int limit) {
        String heavy = "HEAVY";                         // effectively final: never reassigned

        class Label {                                   // a local class
            private final int weight;

            Label(int weight) {
                this.weight = weight;
            }

            String text() {
                String tag = weight > limit ? " " + heavy : "";   // captured locals
                return weight + " " + unit + tag;                // field via Ex4LocalClass.this
            }
        }

        List<String> result = new ArrayList<>();
        for (int w : weights) {
            result.add(new Label(w).text());
        }
        return result;
    }

    static String countDemo() {
        int count = 0;
        class Step {
            int next() {
                // count++;
                // error: local variables referenced from an inner class must be final or effectively final
                //                 count++;
                //                 ^
                return count + 1;
            }
        }
        int[] box = {0};                                // the classic workaround: change the array, not the variable
        class Tally {
            void add() {
                box[0]++;
            }
        }
        Tally t = new Tally();
        t.add();
        t.add();
        return "Step: " + new Step().next() + ", Tally: " + box[0];
    }

    static String laterChange() {
        String greeting = "hi";
        class Greeter {
            String greet() {
                return greeting + "!";
            }
        }
        // greeting = "hello";
        // error: local variables referenced from an inner class must be final or effectively final
        //                 return greeting + "!";
        //                        ^
        return new Greeter().greet() + " " + Greeter.class.getName();
    }

    public static void main(String[] args) {
        System.out.println(new Ex4LocalClass().labels(List.of(3, 12, 7), 10));
        System.out.println(countDemo());
        System.out.println(laterChange());

        // Local records, enums and interfaces are implicitly static: they capture nothing.
        record Pair(String key, int value) {}
        enum Size { SMALL, LARGE }
        System.out.println(new Pair("size", 2) + " " + Size.LARGE + " " + Pair.class.getName());
    }
}
