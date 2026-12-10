// Uses BankAccount only through its public methods.
public class BankDemo {
    public static void main(String[] args) {
        BankAccount ada = new BankAccount("Ada", 100);
        BankAccount linus = new BankAccount("Linus");    // uses this(owner, 0)

        ada.deposit(50);
        ada.withdraw(30);
        linus.deposit(20);
        System.out.println(ada);
        System.out.println(linus);
        System.out.println("Accounts opened: " + BankAccount.accountsOpened());

        // Every rule is checked inside the class, so no caller can break it.
        // try/catch lets the demo keep going after each error (lesson 12).
        try {
            linus.withdraw(500);
        } catch (IllegalArgumentException e) {
            System.out.println("Refused: " + e.getMessage());
        }
        try {
            ada.deposit(BankAccount.MAX_DEPOSIT + 1);
        } catch (IllegalArgumentException e) {
            System.out.println("Refused: " + e.getMessage());
        }
        try {
            new BankAccount("Grace", -5);
        } catch (IllegalArgumentException e) {
            System.out.println("Refused: " + e.getMessage());
        }

        System.out.println("Still: " + ada + " / " + linus);
        System.out.println("Accounts opened: " + BankAccount.accountsOpened());
    }
}
