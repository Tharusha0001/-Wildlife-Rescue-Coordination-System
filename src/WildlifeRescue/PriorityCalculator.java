package WildlifeRescue;

/** Calculates the priority score and category of an incident. */
public class PriorityCalculator {
    private static final String[] RISKY_PLACES =
            {"road", "highway", "roof", "river", "railway", "construction"};

    public int calculateScore(RescueIncident incident) {
        int score = 0;

        Condition c = incident.getCondition();
        if (c == Condition.INJURED) {
            score += 40;
        } else if (c == Condition.TRAPPED) {
            score += 30;
        } else if (c == Condition.ABANDONED) {
            score += 20;
        } else {
            score += 10;
        }


        if (incident.isImmediateDanger()) {
            score += 30;
        }


        score += Math.min(incident.getAnimal().getCount(), 5) * 3;


        String location = incident.getLocation().toLowerCase();
        for (String place : RISKY_PLACES) {
            if (location.contains(place)) {
                score += 10;
                break;
            }
        }


        score += incident.getAnimal().handlingRisk();
        return score;
    }

    public PriorityLevel classify(int score) {
        if (score >= 75) {
            return PriorityLevel.CRITICAL;
        } else if (score >= 55) {
            return PriorityLevel.HIGH;
        } else if (score >= 35) {
            return PriorityLevel.MEDIUM;
        }
        return PriorityLevel.LOW;
    }

    public void assess(RescueIncident incident) throws InvalidInputEx {
        int score = calculateScore(incident);
        incident.setPriorityScore(score);
        incident.setPriority(classify(score));
    }
}