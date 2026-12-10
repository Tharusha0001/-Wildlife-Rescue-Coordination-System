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
}