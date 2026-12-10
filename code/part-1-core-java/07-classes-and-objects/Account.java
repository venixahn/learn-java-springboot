// A small class used by Bank.java: fields hold each account's state,
// instance methods act on that state.
public class Account {
    String owner;   // fields: every Account object gets its own copy
    int balance;

    // A constructor fills in the fields when the object is created (lesson 08)
    Account(String owner, int balance) {
        this.owner = owner;       // this.owner is the field, owner is the parameter
        this.balance = balance;
    }

    void deposit(int amount) {
        balance += amount;        // the balance of the object this was called on
    }

    boolean withdraw(int amount) {
        if (amount > balance) {
            return false;
        }
        balance -= amount;
        return true;
    }

    @Override                     // explained in lesson 09
    public String toString() {
        return owner + " (" + balance + ")";
    }
}
