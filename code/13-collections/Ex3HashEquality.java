// Exercise 3: a HashSet finds duplicates with hashCode() first and equals()
// second. A class that overrides neither, or only equals, lets "equal"
// objects in twice. A record generates both, so the set works.
import java.util.HashSet;
import java.util.Set;

class Ex3PlainCard {                        // no equals, no hashCode
    private final String rank;
    private final String suit;

    Ex3PlainCard(String rank, String suit) {
        this.rank = rank;
        this.suit = suit;
    }

    @Override
    public String toString() {
        return rank + " of " + suit;
    }
}

class Ex3EqualsOnlyCard {                   // equals, but no hashCode (lesson 09's mistake)
    private final String rank;
    private final String suit;

    Ex3EqualsOnlyCard(String rank, String suit) {
        this.rank = rank;
        this.suit = suit;
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof Ex3EqualsOnlyCard other
                && rank.equals(other.rank) && suit.equals(other.suit);
    }

    @Override
    public String toString() {
        return rank + " of " + suit;
    }
}

record Ex3Card(String rank, String suit) { }    // equals and hashCode generated

public class Ex3HashEquality {
    public static void main(String[] args) {
        Set<Ex3PlainCard> plain = new HashSet<>();
        plain.add(new Ex3PlainCard("Ace", "Spades"));
        plain.add(new Ex3PlainCard("Ace", "Spades"));
        System.out.println("plain class:  size " + plain.size()
                + ", contains a new Ace? " + plain.contains(new Ex3PlainCard("Ace", "Spades")));

        Ex3EqualsOnlyCard e1 = new Ex3EqualsOnlyCard("Ace", "Spades");
        Ex3EqualsOnlyCard e2 = new Ex3EqualsOnlyCard("Ace", "Spades");
        Set<Ex3EqualsOnlyCard> half = new HashSet<>();
        half.add(e1);
        half.add(e2);
        System.out.println("equals only:  e1.equals(e2) " + e1.equals(e2)
                + ", same hashCode " + (e1.hashCode() == e2.hashCode())
                + ", size " + half.size());

        Set<Ex3Card> cards = new HashSet<>();
        cards.add(new Ex3Card("Ace", "Spades"));
        cards.add(new Ex3Card("Ace", "Spades"));
        System.out.println("record:       size " + cards.size()
                + ", contains a new Ace? " + cards.contains(new Ex3Card("Ace", "Spades")));
        System.out.println(cards);
    }
}
