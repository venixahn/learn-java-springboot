public class Strings {
    public static void main(String[] args) {
        String raw = "   ada LOVELACE , ada@example.com   ";

        String line = raw.strip();                         // remove outer whitespace
        int comma = line.indexOf(",");                     // position of the comma
        String name = line.substring(0, comma).strip();    // "ada LOVELACE"
        String email = line.substring(comma + 1).strip();  // "ada@example.com"

        String first = name.split(" ")[0];
        String last = name.split(" ")[1];
        String pretty = first.substring(0, 1).toUpperCase() + first.substring(1).toLowerCase()
                + " " + last.charAt(0) + last.substring(1).toLowerCase();

        boolean validEmail = !email.isBlank() && email.contains("@");
        String domain = email.substring(email.indexOf("@") + 1);

        String card = """
                +--------------------------+
                | %-24s |
                | %-24s |
                +--------------------------+
                """.formatted(pretty, domain);

        System.out.println("Name:   " + pretty + " (" + pretty.length() + " chars)");
        System.out.println("Email:  " + email + (validEmail ? " (ok)" : " (invalid)"));
        System.out.println("Same?   " + "ada@example.com".equals(email));
        System.out.print(card);
    }
}
