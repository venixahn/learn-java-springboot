// A small bank account that protects its own rules (invariants):
//   - the balance is never negative
//   - every account gets a unique, unchangeable id
// Fields are private; the only way in is through the public methods.
public class BankAccount {
    public static final int MAX_DEPOSIT = 10_000;   // a constant shared by all accounts
    private static int nextId = 1;                  // one counter for the whole class

    private final int id;          // set once in the constructor, never changes
    private final String owner;
    private int balance;           // whole euros, to keep it simple

    public BankAccount(String owner) {
        this(owner, 0);            // chain to the two-argument constructor
    }

    public BankAccount(String owner, int openingBalance) {
        if (owner == null || owner.isBlank()) {
            throw new IllegalArgumentException("owner must not be blank");
        }
        if (openingBalance < 0) {
            throw new IllegalArgumentException("opening balance must be >= 0, was " + openingBalance);
        }
        this.id = nextId++;
        this.owner = owner;
        this.balance = openingBalance;
    }

    public void deposit(int amount) {
        if (amount <= 0 || amount > MAX_DEPOSIT) {
            throw new IllegalArgumentException("deposit must be 1.." + MAX_DEPOSIT + ", was " + amount);
        }
        balance += amount;
    }

    public void withdraw(int amount) {
        if (amount <= 0) {
            throw new IllegalArgumentException("withdrawal must be positive, was " + amount);
        }
        if (amount > balance) {
            throw new IllegalArgumentException("insufficient funds: balance " + balance + ", asked " + amount);
        }
        balance -= amount;
    }

    public int getId() {
        return id;
    }

    public String getOwner() {
        return owner;
    }

    public int getBalance() {
        return balance;
    }

    // No setBalance(...): the balance only changes through deposit and withdraw.

    public static int accountsOpened() {
        return nextId - 1;
    }

    @Override
    public String toString() {
        return "#" + id + " " + owner + ": " + balance + " EUR";
    }
}
