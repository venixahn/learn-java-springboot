// Full example: several Account objects in an array, an alias,
// and static methods that change objects through their parameters.
import java.util.Arrays;

public class Bank {
    public static void main(String[] args) {
        Account[] accounts = new Account[3];
        System.out.println("new array: " + Arrays.toString(accounts));

        accounts[0] = new Account("Ada", 100);
        accounts[1] = new Account("Linus", 20);
        accounts[2] = new Account("Grace", 250);
        System.out.println("filled:    " + Arrays.toString(accounts));

        Account fav = accounts[1];      // alias: same object as accounts[1]
        fav.deposit(30);
        System.out.println("via the array: " + accounts[1]);

        System.out.println("Ada -> Linus 70:    " + transfer(accounts[0], accounts[1], 70));
        System.out.println("Grace -> Ada 500:   " + transfer(accounts[2], accounts[0], 500));
        for (Account a : accounts) {
            System.out.println("  " + a);
        }
        System.out.println("richest: " + richest(accounts).owner);

        Account twin = new Account("Linus", 120);
        System.out.println("fav == accounts[1]: " + (fav == accounts[1]));
        System.out.println("twin == fav:        " + (twin == fav));
        System.out.println("twin.equals(fav):   " + twin.equals(fav));
    }

    // Both parameters are copies of references, so the changes reach the caller's objects
    static boolean transfer(Account from, Account to, int amount) {
        if (!from.withdraw(amount)) {
            return false;
        }
        to.deposit(amount);
        return true;
    }

    static Account richest(Account[] list) {
        Account best = list[0];
        for (Account a : list) {
            if (a.balance > best.balance) {
                best = a;
            }
        }
        return best;
    }
}
