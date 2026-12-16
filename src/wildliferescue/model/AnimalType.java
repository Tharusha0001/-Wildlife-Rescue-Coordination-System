package wildliferescue.model;

import wildliferescue.exception.InvalidInputException;

public class AnimalType extends Label {
    public static final AnimalType BIRD = new AnimalType("BIRD", 0);
    public static final AnimalType REPTILE = new AnimalType("REPTILE", 1);
    public static final AnimalType MAMMAL = new AnimalType("MAMMAL", 2);
    private static final AnimalType[] ALL = {BIRD, REPTILE, MAMMAL};

    private AnimalType(String name, int rank) {
        super(name, rank);
    }

    public static AnimalType parse(String text) throws InvalidInputException {
        AnimalType result = (AnimalType) find(ALL, text);
        if (result == null) {
            throw new InvalidInputException("Invalid animal type: " + text);
        }
        return result;
    }
}

