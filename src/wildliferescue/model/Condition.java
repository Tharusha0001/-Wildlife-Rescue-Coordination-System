package wildliferescue.model;

import wildliferescue.exception.InvalidInputException;

public class Condition extends Label {
    public static final Condition INJURED = new Condition("INJURED", 0);
    public static final Condition TRAPPED = new Condition("TRAPPED", 1);
    public static final Condition DISPLACED = new Condition("DISPLACED", 2);
    public static final Condition ABANDONED = new Condition("ABANDONED", 3);

    private static final Condition[] ALL = {INJURED, TRAPPED, DISPLACED, ABANDONED};

    private Condition(String name, int rank) {
        super(name, rank);
    }

    public static Condition parse(String text) throws InvalidInputException {
        Condition result = (Condition) find(ALL, text);
        if (result == null) {
            throw new InvalidInputException("Invalid condition: " + text);
        }
        return result;
    }
}