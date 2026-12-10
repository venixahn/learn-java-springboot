// Exercise 3: fields get default values, local variables don't.
// A reference that is null points to no object, and using it throws a
// NullPointerException with a "helpful" message that names the null part.
class Profile {
    String name;
    int age;
    double score;
    boolean active;
    char initial;
    int[] tags;
    Profile friend;

    int nameLength() {
        return name.length();
    }
}

public class Ex3DefaultsAndNull {
    public static void main(String[] args) {
        Profile p = new Profile();
        System.out.println("name = " + p.name + ", age = " + p.age + ", score = " + p.score);
        System.out.println("active = " + p.active + ", initial = " + (int) p.initial
                + ", tags = " + p.tags + ", friend = " + p.friend);

        // A local variable has no default. Broken version:
        //     int total;
        //     System.out.println("total = " + total);
        // javac says:
        //     Ex3DefaultsAndNull.java:35: error: variable total might not have been initialized
        //             System.out.println("total = " + total);
        //                                             ^
        //     1 error
        // Fixed: give it a value first.
        int total = 0;
        System.out.println("total = " + total);

        // try/catch lets the program keep going after the error (lesson 12)
        try {
            p.nameLength();
        } catch (NullPointerException e) {
            System.out.println("p.nameLength()     -> " + e.getMessage());
        }
        try {
            System.out.println(p.friend.age);
        } catch (NullPointerException e) {
            System.out.println("p.friend.age       -> " + e.getMessage());
        }
        Profile nobody = null;
        try {
            nobody.age = 30;
        } catch (NullPointerException e) {
            System.out.println("nobody.age = 30    -> " + e.getMessage());
        }

        p.name = "Ada";
        p.friend = new Profile();
        p.friend.age = 36;
        System.out.println("after filling in: nameLength = " + p.nameLength() + ", friend.age = " + p.friend.age);
        if (nobody == null) {
            System.out.println("checking with == null first avoids the exception");
        }
    }
}
