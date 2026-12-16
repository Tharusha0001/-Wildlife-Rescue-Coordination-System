package wildliferescue.model;

import wildliferescue.exception.InvalidInputException;

public class TeamStatus extends Label {
    public static final TeamStatus AVAILABLE = new TeamStatus("AVAILABLE", 0);
    public static final TeamStatus ASSIGNED = new TeamStatus("ASSIGNED", 1);
    public static final TeamStatus UNAVAILABLE = new TeamStatus("UNAVAILABLE", 2);

    private static final TeamStatus[] ALL = {AVAILABLE, ASSIGNED, UNAVAILABLE};

    private TeamStatus(String name, int rank) {
        super(name, rank);
    }

    public static TeamStatus parse(String text) throws InvalidInputException {
        TeamStatus result = (TeamStatus) find(ALL, text);
        if (result == null) {
            throw new InvalidInputException("Invalid team status: " + text);
        }
        return result;
    }
}