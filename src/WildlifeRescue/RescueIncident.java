package WildlifeRescue;

import java.util.ArrayList;
import java.util.List;

public class RescueIncident implements Reportable, Comparable<RescueIncident> {
    private final String incidentId;
    private final Animal animal;
    private final Condition condition;
    private final String location;
    private final boolean immediateDanger;
    private final List<String> specialRequirements;
    private final String reporterContact;
    private int priorityScore;
    private PriorityLevel priority = PriorityLevel.LOW;
    private IncidentStatus status = IncidentStatus.REPORTED;
    private String assignedTeamId = "";

    public RescueIncident(String incidentId, Animal animal, Condition condition, String location,
                          boolean immediateDanger, List<String> specialRequirements,
                          String reporterContact) throws InvalidInputEx {
        if (location == null || location.trim().isEmpty()) {
            throw new InvalidInputEx("Location is missing.");
        }
        if (reporterContact == null || reporterContact.trim().isEmpty()) {
            throw new InvalidInputEx("Reporter contact details are missing.");
        }
        this.incidentId = incidentId;
        this.animal = animal;
        this.condition = condition;
        this.location = location.trim().replace(",", " ");
        this.immediateDanger = immediateDanger;
        this.specialRequirements = new ArrayList<>(specialRequirements);
        this.reporterContact = reporterContact.trim().replace(",", " ");
    }
}