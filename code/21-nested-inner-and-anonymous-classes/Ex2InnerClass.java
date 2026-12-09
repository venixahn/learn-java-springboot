// Exercise 2: inner (non-static member) classes. Every inner object is tied to
// one outer object: it reads the outer's private fields, names it with
// Outer.this, and is created with outer.new Inner().
class Ex2Account {
    private final String owner;
    private int balance;
    private int nextId = 1;

    Ex2Account(String owner, int balance) {
        this.owner = owner;
        this.balance = balance;
    }

    class Transaction {                                 // inner class: no 'static'
        private final int id;
        private final int amount;

        Transaction(int amount) {
            this.id = nextId++;                         // the outer object's field
            this.amount = amount;
        }

        void apply() {
            balance += amount;                          // changes the outer object
        }

        String describe() {
            return owner + " #" + id + ": " + amount;
        }

        String shadowing() {
            String owner = "local variable";
            return owner + " / " + this.id + " / " + Ex2Account.this.owner;
        }
    }

    Transaction deposit(int amount) {
        Transaction t = new Transaction(amount);        // inside: 'this' is the outer
        t.apply();
        return t;
    }

    int balance() {
        return balance;
    }
}

public class Ex2InnerClass {
    public static void main(String[] args) {
        Ex2Account ana = new Ex2Account("Ana", 100);
        Ex2Account ben = new Ex2Account("Ben", 50);

        Ex2Account.Transaction t1 = ana.deposit(25);
        Ex2Account.Transaction t2 = ana.new Transaction(-40);   // outer.new Inner()
        t2.apply();
        Ex2Account.Transaction t3 = ben.new Transaction(10);
        t3.apply();

        System.out.println(t1.describe());
        System.out.println(t2.describe());
        System.out.println(t3.describe());
        System.out.println("Ana: " + ana.balance() + ", Ben: " + ben.balance());
        System.out.println("shadowing: " + t1.shadowing());

        // Ex2Account.Transaction t4 = new Ex2Account.Transaction(5);
        // error: an enclosing instance that contains Ex2Account.Transaction is required
        //         Ex2Account.Transaction t4 = new Ex2Account.Transaction(5);
        //                                     ^
    }
}
