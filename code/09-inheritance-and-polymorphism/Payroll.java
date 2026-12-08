// Full example for lesson 09: a small class hierarchy and a polymorphic payroll.
// Employee is the parent; Manager and Intern extend it and override monthlyPay().
public class Payroll {
    public static void main(String[] args) {
        Employee[] staff = {
            new Employee("Ada", 4000),
            new Manager("Grace", 5000, 3),
            new Intern("Linus", 1500),
            new Manager("Alan", 5500, 2)
        };

        int total = 0;
        for (Employee e : staff) {
            int pay = e.monthlyPay();          // dynamic dispatch: the object's class decides
            total += pay;
            System.out.println(e + " -> " + pay);
        }
        System.out.println("Total: " + total);

        for (Employee e : staff) {
            if (e instanceof Manager m) {      // pattern matching: test and cast in one step
                System.out.println(m.getName() + " leads " + m.getTeamSize() + " people");
            }
        }
    }
}

class Employee {
    private final String name;
    private final int baseSalary;

    Employee(String name, int baseSalary) {
        this.name = name;
        this.baseSalary = baseSalary;
    }

    String getName() {
        return name;
    }

    int getBaseSalary() {
        return baseSalary;
    }

    int monthlyPay() {
        return baseSalary;
    }

    @Override
    public String toString() {
        return getClass().getSimpleName() + "(" + name + ")";
    }
}

class Manager extends Employee {
    private final int teamSize;

    Manager(String name, int baseSalary, int teamSize) {
        super(name, baseSalary);               // the Employee part is built first
        this.teamSize = teamSize;
    }

    int getTeamSize() {
        return teamSize;
    }

    @Override
    int monthlyPay() {
        return super.monthlyPay() + 200 * teamSize;   // reuse the parent's logic, then add to it
    }
}

class Intern extends Employee {
    Intern(String name, int baseSalary) {
        super(name, baseSalary);
    }

    @Override
    int monthlyPay() {
        return getBaseSalary() / 2;            // private baseSalary is reached through a getter
    }
}
