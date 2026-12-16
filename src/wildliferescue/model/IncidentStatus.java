package wildliferescue.model;

import wildliferescue.exception.InvalidInputException;

public class IncidentStatus extends Label {
    public static final IncidentStatus REPORTED = new IncidentStatus("REPORTED", 0);
    public static final IncidentStatus PENDING_ASSIGNMENT = new IncidentStatus("PENDING_ASSIGNMENT", 1);
    public static final IncidentStatus ASSIGNED = new IncidentStatus("ASSIGNED", 2);
    public static final IncidentStatus IN_PROGRESS = new IncidentStatus("IN_PROGRESS", 3);
    public static final IncidentStatus COMPLETED = new IncidentStatus("COMPLETED", 4);

    private static final IncidentStatus[] ALL =
            {REPORTED, PENDING_ASSIGNMENT, ASSIGNED, IN_PROGRESS, COMPLETED};

    private IncidentStatus(String name, int rank) {
        super(name, rank);
    }

    public boolean canMoveTo(IncidentStatus next) {
        if (this == ASSIGNED) {
            return next == IN_PROGRESS || next == COMPLETED;
        }
        return this == IN_PROGRESS && next == COMPLETED;
    }

    public boolean isWaitingForTeam() {
        return this == REPORTED || this == PENDING_ASSIGNMENT;
    }
    public static IncidentStatus parse(String text) throws InvalidInputException {
        IncidentStatus result = (IncidentStatus) find(ALL, text);
        if (result == null) {
            throw new InvalidInputException("Invalid status: " + text);
        }
        return result;
    }
}