// Exercise 5: custom exceptions. A checked one (extends Exception) for a
// situation the caller is expected to handle; an unchecked one
// (extends RuntimeException) for a broken rule. Then wrapping: a low-level
// exception becomes the "cause" of a higher-level one, so no detail is lost.

class Ex5WrongPinException extends Exception {          // checked
    private final int triesLeft;

    Ex5WrongPinException(int triesLeft) {
        super("wrong PIN, tries left: " + triesLeft);
        this.triesLeft = triesLeft;
    }

    int getTriesLeft() {
        return triesLeft;
    }
}

class Ex5CardLockedException extends RuntimeException { // unchecked
    Ex5CardLockedException(String message) {
        super(message);
    }
}

class Ex5ConfigException extends RuntimeException {
    Ex5ConfigException(String message, Throwable cause) {
        super(message, cause);                          // keep the original as the cause
    }
}

class Ex5Card {
    private final String pin;
    private int tries = 3;

    Ex5Card(String pin) {
        this.pin = pin;
    }

    void unlock(String attempt) throws Ex5WrongPinException {
        if (tries == 0) {
            throw new Ex5CardLockedException("card is locked");
        }
        if (!pin.equals(attempt)) {
            tries--;
            throw new Ex5WrongPinException(tries);
        }
        tries = 3;
    }
}

public class Ex5CustomExceptions {
    static int readLimit(String text) {
        try {
            return Integer.parseInt(text);
        } catch (NumberFormatException e) {
            throw new Ex5ConfigException("bad daily limit in config: " + text, e);
        }
    }

    public static void main(String[] args) {
        Ex5Card card = new Ex5Card("4321");
        String[] attempts = {"4321", "0000", "1234", "9999", "4321"};
        for (String a : attempts) {
            try {
                card.unlock(a);
                System.out.println(a + ": unlocked");
            } catch (Ex5WrongPinException e) {
                System.out.println(a + ": " + e.getMessage()
                        + (e.getTriesLeft() == 0 ? " (now locked)" : ""));
            } catch (Ex5CardLockedException e) {
                System.out.println(a + ": " + e.getMessage());
            }
        }

        System.out.println("limit = " + readLimit("500"));
        try {
            readLimit("5OO");                           // letter O, not zero
        } catch (Ex5ConfigException e) {
            System.out.println("message: " + e.getMessage());
            System.out.println("cause:   " + e.getCause());
            e.printStackTrace(System.out);
        }
    }
}
