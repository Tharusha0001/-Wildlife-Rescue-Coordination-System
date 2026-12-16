package wildliferescue.model;

import wildliferescue.exception.InvalidInputException;
public abstract class Animal {
    private final AnimalType type;
    private final int count;

    protected Animal(AnimalType type, int count) throws InvalidInputException {
        if (count <= 0) {
            throw new InvalidInputException("Number of animals must be at least 1.");
        }
        this.type = type;
        this.count = count;
    }

    public abstract int handlingRisk();

    public AnimalType getType() {
        return type;
    }

    public int getCount() {
        return count;
    }

    public static Animal create(String typeText, int count) throws InvalidInputException {
        AnimalType t = AnimalType.parse(typeText);
        if (t == AnimalType.BIRD) {
            return new Bird(count);
        } else if (t == AnimalType.REPTILE) {
            return new Reptile(count);
        } else {
            return new Mammal(count);
        }
    }
}