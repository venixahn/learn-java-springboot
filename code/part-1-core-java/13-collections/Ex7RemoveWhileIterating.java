// Exercise 7: removing from a list inside its own for-each loop throws
// ConcurrentModificationException. Iterator.remove and removeIf are the fixes.
import java.util.ArrayList;
import java.util.ConcurrentModificationException;
import java.util.Iterator;
import java.util.List;

public class Ex7RemoveWhileIterating {
    public static void main(String[] args) {
        List<String> start = List.of("write", "skip-tests", "deploy", "skip-docs", "review");

        List<String> tasks = new ArrayList<>(start);
        try {
            for (String t : tasks) {
                if (t.startsWith("skip")) {
                    tasks.remove(t);            // changes the list under the loop
                }
            }
        } catch (ConcurrentModificationException e) {
            e.printStackTrace(System.out);
        }
        System.out.println("left half-done: " + tasks);

        List<String> viaIterator = new ArrayList<>(start);
        Iterator<String> it = viaIterator.iterator();
        while (it.hasNext()) {
            String t = it.next();
            if (t.startsWith("skip")) {
                it.remove();                    // removes the element next() just returned
            }
        }
        System.out.println("Iterator.remove: " + viaIterator);

        List<String> viaRemoveIf = new ArrayList<>(start);
        viaRemoveIf.removeIf(t -> t.startsWith("skip"));   // a lambda (lesson 15)
        System.out.println("removeIf:        " + viaRemoveIf);
    }
}
