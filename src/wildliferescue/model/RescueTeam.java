package wildliferescue.model;

import wildliferescue.exception.InvalidInputException;
import wildliferescue.exception.TeamAssignmentException;

import java.util.ArrayList;
import java.util.List;

public class RescueTeam implements Reportable, Comparable<RescueTeam> {
    private final String teamId;
    private final List<String> members;
    private final List<AnimalType> categories;
    private final List<String> skills;          // stored in lower case
    private final List<Equipment> equipment;    // created by the team itself (composition)
    private TeamStatus status;
    private final int maxIncidents;
    private int currentLoad;

    public RescueTeam(String teamId, List<String> members, List<AnimalType> categories,
                      List<String> skills, List<String> equipmentNames, TeamStatus status,
                      int maxIncidents, int currentLoad) throws InvalidInputException {
        if (teamId == null || teamId.trim().isEmpty()) {
            throw new InvalidInputException("Team ID is missing.");
        }
        if (members.isEmpty()) {
            throw new InvalidInputException("Team " + teamId + " must have at least one member.");
        }
        if (categories.isEmpty()) {
            throw new InvalidInputException("Team " + teamId + " must handle at least one animal category.");
        }
        if (maxIncidents < 1 || currentLoad < 0 || currentLoad > maxIncidents) {
            throw new InvalidInputException("Invalid workload values for team " + teamId);
        }
        this.teamId = teamId;
        this.members = new ArrayList<>(members);
        this.categories = new ArrayList<>(categories);
        this.skills = new ArrayList<>();
        for (String s : skills) {
            this.skills.add(s.trim().toLowerCase());
        }
        this.equipment = new ArrayList<>();
        for (String name : equipmentNames) {
            this.equipment.add(new Equipment(name));
        }
        this.maxIncidents = maxIncidents;
        this.currentLoad = currentLoad;
        // a team that is already at full workload cannot be AVAILABLE
        this.status = (status == TeamStatus.AVAILABLE && currentLoad >= maxIncidents) ? TeamStatus.ASSIGNED : status;
    }
    public synchronized boolean isAvailable() {
        return status == TeamStatus.AVAILABLE && currentLoad < maxIncidents;
    }

    public boolean canHandle(AnimalType type) {
        return categories.contains(type);
    }

    public boolean hasEquipment(String name) {
        String wanted = name.trim().toLowerCase();
        for (Equipment e : equipment) {
            if (e.getName().equals(wanted)) {
                return true;
            }
        }
        return false;
    }

    public boolean meetsRequirements(List<String> requirements) {
        return missingRequirements(requirements).isEmpty();
    }

    public List<String> missingRequirements(List<String> requirements) {
        List<String> missing = new ArrayList<>();
        for (String r : requirements) {
            String wanted = r.trim().toLowerCase();
            if (!hasEquipment(wanted) && !skills.contains(wanted)) {
                missing.add(wanted);
            }
        }
        return missing;
    }

    public synchronized void setStatus(TeamStatus newStatus) throws InvalidInputException {
        if (newStatus == TeamStatus.ASSIGNED) {
            throw new InvalidInputException("ASSIGNED is set automatically when a team is assigned to incidents.");
        }
        if (newStatus == TeamStatus.AVAILABLE && currentLoad >= maxIncidents) {
            throw new InvalidInputException("Team " + teamId + " is at full workload and cannot be set to AVAILABLE.");
        }
        this.status = newStatus;
    }

    public synchronized void assign() throws TeamAssignmentException {
        if (!isAvailable()) {
            throw new TeamAssignmentException("Team " + teamId + " is not available.");
        }
        currentLoad++;
        if (currentLoad >= maxIncidents) {
            status = TeamStatus.ASSIGNED;
        }
    }

    public synchronized void release() {
        if (currentLoad > 0) {
            currentLoad--;
        }
        if (status == TeamStatus.ASSIGNED && currentLoad < maxIncidents) {
            status = TeamStatus.AVAILABLE;
        }
    }

    public String getTeamId() { return teamId; }
    public List<String> getMembers() { return new ArrayList<>(members); }
    public List<AnimalType> getCategories() { return new ArrayList<>(categories); }
    public List<String> getSkills() { return new ArrayList<>(skills); }
    public List<Equipment> getEquipment() { return new ArrayList<>(equipment); }
    public TeamStatus getStatus() { return status; }
    public int getMaxIncidents() { return maxIncidents; }
    public int getCurrentLoad() { return currentLoad; }

    /** Least busy team first. */
    @Override
    public int compareTo(RescueTeam other) {
        return Integer.compare(currentLoad, other.currentLoad);
    }

    @Override
    public String toReportLine() {
        return String.format("%-5s %-11s load %d/%d  animals %s  members %d",
                teamId, status, currentLoad, maxIncidents, categories, members.size());
    }

    @Override
    public String toString() {
        return String.format("%s | members=%s | animals=%s | skills=%s | equipment=%s | %s | load=%d/%d",
                teamId, members, categories, skills, equipment, status, currentLoad, maxIncidents);
    }
}