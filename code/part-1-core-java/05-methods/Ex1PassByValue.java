// Exercise 1: Java is always pass-by-value.
//
// A method gets a COPY of each argument. Assigning a new value to the
// parameter changes only the copy; the caller's variable is untouched.
public class Ex1PassByValue {
    public static void main(String[] args) {
        int score = 5;
        addTen(score);
        System.out.println("after addTen:     score = " + score);

        String word = "hello";
        shout(word);
        System.out.println("after shout:      word  = " + word);

        // The fix: return the new value and let the caller store it
        score = plusTen(score);
        word = shouted(word);
        System.out.println("with return:      score = " + score + ", word = " + word);
    }

    static void addTen(int n) {
        n = n + 10;                                  // changes the copy only
        System.out.println("inside addTen:    n     = " + n);
    }

    static void shout(String s) {
        s = s.toUpperCase() + "!";                   // s now points to a NEW string; word doesn't
        System.out.println("inside shout:     s     = " + s);
    }

    static int plusTen(int n) {
        return n + 10;
    }

    static String shouted(String s) {
        return s.toUpperCase() + "!";
    }
}
