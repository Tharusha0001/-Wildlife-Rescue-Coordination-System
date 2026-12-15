package wildliferescue;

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
                          String reporterContact) throws InvalidInputException {
        if (location == null || location.trim().isEmpty()) {
            throw new InvalidInputException("Location is missing.");
        }
        if (reporterContact == null || reporterContact.trim().isEmpty()) {
            throw new InvalidInputException("Reporter contact details are missing.");
        }
        this.incidentId = incidentId;
        this.animal = animal;
        this.condition = condition;
        this.location = location.trim().replace(",", " ");
        this.immediateDanger = immediateDanger;
        this.specialRequirements = new ArrayList<>(specialRequirements);
        this.reporterContact = reporterContact.trim().replace(",", " ");
    }
    public String getIncidentId() { return incidentId; }
    public Animal getAnimal() { return animal; }
    public Condition getCondition() { return condition; }
    public String getLocation() { return location; }
    public boolean isImmediateDanger() { return immediateDanger; }
    public List<String> getSpecialRequirements() { return new ArrayList<>(specialRequirements); }
    public String getReporterContact() { return reporterContact; }
    public int getPriorityScore() { return priorityScore; }
    public PriorityLevel getPriority() { return priority; }
    public IncidentStatus getStatus() { return status; }
    public String getAssignedTeamId() { return assignedTeamId; }

    public void setPriorityScore(int score) throws InvalidInputException {
        if (score < 0) {
            throw new InvalidInputException("Invalid priority score: " + score);
        }
        this.priorityScore = score;
    }

    public void setPriority(PriorityLevel priority) { this.priority = priority; }

    public void setStatus(IncidentStatus status) { this.status = status; }

    public void setAssignedTeamId(String teamId) {
        this.assignedTeamId = (teamId == null) ? "" : teamId;
    }

    @Override
    public int compareTo(RescueIncident other) {
        int byLevel = Integer.compare(priority.getRank(), other.priority.getRank());
        if (byLevel != 0) {
            return byLevel;
        }
        return Integer.compare(other.priorityScore, priorityScore);
    }

    @Override
    public String toReportLine() {
        String team = assignedTeamId.isEmpty() ? "no team" : "team " + assignedTeamId;
        return String.format("%-9s %-8s %-7s x%d  %-9s at %s  (%s)",
                incidentId, priority, animal.getType(), animal.getCount(), condition, location, team);
    }

    @Override
    public String toString() {
        String team = assignedTeamId.isEmpty() ? "-" : assignedTeamId;
        return String.format("%s | %s x%d | %s | %s | score=%d [%s] | %s | team=%s",
                incidentId, animal.getType(), animal.getCount(), condition, location,
                priorityScore, priority, status, team);
    }
}