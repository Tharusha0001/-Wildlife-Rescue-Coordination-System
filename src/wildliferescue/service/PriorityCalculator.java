package wildliferescue.service;

import wildliferescue.exception.InvalidInputException;
import wildliferescue.model.Condition;
import wildliferescue.model.PriorityLevel;
import wildliferescue.model.RescueIncident;

public class PriorityCalculator {

    private static final int INJURED_POINTS = 40;
    private static final int TRAPPED_POINTS = 30;
    private static final int ABANDONED_POINTS = 20;
    private static final int DISPLACED_POINTS = 10;

    private static final int IMMEDIATE_DANGER_POINTS = 30;
    private static final int POINTS_PER_ANIMAL = 3;
    private static final int MAX_ANIMALS_COUNTED = 5;
    private static final int RISKY_LOCATION_POINTS = 10;
    private static final String[] RISKY_PLACES =
            {"road", "highway", "roof", "river", "railway", "construction"};

    private static final int CRITICAL_MIN_SCORE = 75;
    private static final int HIGH_MIN_SCORE = 55;
    private static final int MEDIUM_MIN_SCORE = 35;

    public int calculateScore(RescueIncident incident) {
        int score = conditionPoints(incident.getCondition());

        if (incident.isImmediateDanger()) {
            score += IMMEDIATE_DANGER_POINTS;
        }
        score += Math.min(incident.getAnimal().getCount(), MAX_ANIMALS_COUNTED) * POINTS_PER_ANIMAL;
        if (isRiskyLocation(incident.getLocation())) {
            score += RISKY_LOCATION_POINTS;
        }
        score += incident.getAnimal().handlingRisk();      // polymorphism: Bird, Reptile or Mammal
        return score;
    }

    private int conditionPoints(Condition condition) {
        if (condition == Condition.INJURED) {
            return INJURED_POINTS;
        } else if (condition == Condition.TRAPPED) {
            return TRAPPED_POINTS;
        } else if (condition == Condition.ABANDONED) {
            return ABANDONED_POINTS;
        }
        return DISPLACED_POINTS;
    }

    private boolean isRiskyLocation(String location) {
        String text = location.toLowerCase();
        for (String place : RISKY_PLACES) {
            if (text.contains(place)) {
                return true;
            }
        }
        return false;
    }

    /** Converts a score into a priority level. */
    public PriorityLevel classify(int score) {
        if (score >= CRITICAL_MIN_SCORE) {
            return PriorityLevel.CRITICAL;
        } else if (score >= HIGH_MIN_SCORE) {
            return PriorityLevel.HIGH;
        } else if (score >= MEDIUM_MIN_SCORE) {
            return PriorityLevel.MEDIUM;
        }
        return PriorityLevel.LOW;
    }

    public void assess(RescueIncident incident) throws InvalidInputException {
        int score = calculateScore(incident);
        incident.setPriorityScore(score);
        incident.setPriority(classify(score));
    }
}