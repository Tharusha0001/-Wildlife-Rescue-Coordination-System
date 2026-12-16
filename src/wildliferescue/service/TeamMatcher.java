package wildliferescue.service;

import wildliferescue.model.RescueIncident;
import wildliferescue.model.RescueTeam;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class TeamMatcher {

    public List<RescueTeam> findSuitable(RescueIncident incident, List<RescueTeam> teams) {
        List<RescueTeam> result = new ArrayList<>();
        for (RescueTeam team : teams) {
            boolean available = team.isAvailable();
            boolean animalOk = team.canHandle(incident.getAnimal().getType());
            boolean requirementsOk = team.meetsRequirements(incident.getSpecialRequirements());
            if (available && animalOk && requirementsOk) {
                result.add(team);
            }
        }
        Collections.sort(result);
        return result;
    }
}