package WildlifeRescue;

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
                      int maxIncidents, int currentLoad) throws InvalidInputEx {
        if (teamId == null || teamId.trim().isEmpty()) {
            throw new InvalidInputEx("Team ID is missing.");
        }
        if (members.isEmpty()) {
            throw new InvalidInputEx("Team " + teamId + " must have at least one member.");
        }
        if (categories.isEmpty()) {
            throw new InvalidInputEx("Team " + teamId + " must handle at least one animal category.");
        }
        if (maxIncidents < 1 || currentLoad < 0 || currentLoad > maxIncidents) {
            throw new InvalidInputEx("Invalid workload values for team " + teamId);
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
        this.status = status;
        this.maxIncidents = maxIncidents;
        this.currentLoad = currentLoad;
    }
    public boolean isAvailable() {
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

    /** True if every special requirement is covered by equipment or a skill. */
    public boolean meetsRequirements(List<String> requirements) {
        for (String r : requirements) {
            String wanted = r.trim().toLowerCase();
            if (!hasEquipment(wanted) && !skills.contains(wanted)) {
                return false;
            }
        }
        return true;
    }

    public void assign() throws TeamAssignmentEx {
        if (!isAvailable()) {
            throw new TeamAssignmentEx("Team " + teamId + " is not available.");
        }
        currentLoad++;
        if (currentLoad >= maxIncidents) {
            status = TeamStatus.ASSIGNED;
        }
    }

    public void release() {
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
        return toString();
    }

    @Override
    public String toString() {
        return String.format("%s | members=%s | animals=%s | skills=%s | equipment=%s | %s | load=%d/%d",
                teamId, members, categories, skills, equipment, status, currentLoad, maxIncidents);
    }
}