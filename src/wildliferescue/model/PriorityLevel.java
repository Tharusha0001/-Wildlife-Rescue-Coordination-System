package wildliferescue.model;

import wildliferescue.exception.InvalidInputException;

public class PriorityLevel extends Label {
    public static final PriorityLevel CRITICAL = new PriorityLevel("CRITICAL", 0);
    public static final PriorityLevel HIGH = new PriorityLevel("HIGH", 1);
    public static final PriorityLevel MEDIUM = new PriorityLevel("MEDIUM", 2);
    public static final PriorityLevel LOW = new PriorityLevel("LOW", 3);

    private static final PriorityLevel[] ALL = {CRITICAL, HIGH, MEDIUM, LOW};

    private PriorityLevel(String name, int rank) {
        super(name, rank);
    }

    public static PriorityLevel parse(String text) throws InvalidInputException {
        PriorityLevel result = (PriorityLevel) find(ALL, text);
        if (result == null) {
            throw new InvalidInputException("Invalid priority: " + text);
        }
        return result;
    }
}