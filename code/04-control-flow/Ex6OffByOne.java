// Exercise 6: off-by-one errors.
//
// The most common loop bug is running one time too many or one time too few,
// usually from mixing up < and <=.
public class Ex6OffByOne {
    public static void main(String[] args) {
        // "1 to 5" needs <= 5 (or < 6)
        int runs = 0;
        for (int i = 1; i < 5; i++) {
            runs++;
        }
        System.out.println("for (i = 1; i < 5; i++)  runs " + runs + " times");

        runs = 0;
        for (int i = 1; i <= 5; i++) {
            runs++;
        }
        System.out.println("for (i = 1; i <= 5; i++) runs " + runs + " times");

        runs = 0;
        for (int i = 0; i < 5; i++) {
            runs++;
        }
        System.out.println("for (i = 0; i < 5; i++)  runs " + runs + " times");

        // Fence posts: a 10 m fence with a post every 2 m needs 6 posts, not 5
        int posts = 0;
        for (int metre = 0; metre <= 10; metre += 2) {
            posts++;
        }
        System.out.println("Posts for a 10 m fence: " + posts);

        // String indexes run from 0 to length() - 1
        String word = "loop";
        System.out.print("i < length():  ");
        for (int i = 0; i < word.length(); i++) {
            System.out.print(word.charAt(i) + " ");
        }
        System.out.println();

        // One step too far: <= length() reads index 4 of a 4-char string
        System.out.print("i <= length(): ");
        try {
            for (int i = 0; i <= word.length(); i++) {
                System.out.print(word.charAt(i) + " ");
            }
        } catch (StringIndexOutOfBoundsException e) {   // exceptions: lesson 12
            System.out.println();
            System.out.println("  " + e);
        }

        // Going backwards: start at length() - 1, stop after 0
        System.out.print("backwards:     ");
        for (int i = word.length() - 1; i >= 0; i--) {
            System.out.print(word.charAt(i) + " ");
        }
        System.out.println();
    }
}
