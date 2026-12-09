// Exercise 6: reading the keyboard with Scanner. System.in is a stream of
// bytes; Scanner splits it into tokens and lines. In the lesson's runs the
// input is piped in with printf, so no one has to type.
import java.util.Scanner;

public class Ex6ScannerInput {
    public static void main(String[] args) {
        Scanner in = new Scanner(System.in);

        System.out.print("name? ");
        String name = in.nextLine();                 // the whole line
        System.out.println("[" + name + "]");

        System.out.print("age? ");
        int age = in.nextInt();                      // reads "36", leaves the \n behind
        System.out.println("[" + age + "]");

        System.out.print("city? ");
        String wrong = in.nextLine();                // gets the rest of the "36" line: ""
        System.out.println("[" + wrong + "]  <- the leftover newline");
        String city = in.nextLine();                 // the real next line
        System.out.println("city is really [" + city + "]");

        // hasNextInt() peeks without consuming, so bad input can be skipped
        System.out.print("lucky number? ");
        while (!in.hasNextInt()) {
            String bad = in.next();                  // throw away one token
            System.out.print("'" + bad + "' is not a number, again? ");
        }
        int lucky = in.nextInt();
        in.nextLine();                               // consume the rest of that line
        System.out.println("[" + lucky + "]");

        // read the remaining lines until the input ends
        int count = 0;
        while (in.hasNextLine()) {
            String line = in.nextLine();
            count++;
            System.out.println("extra line " + count + ": " + line);
        }
        System.out.println("end of input, " + name + " (" + age + ") from " + city);
    }
}
