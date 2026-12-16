package wildliferescue.model;

import wildliferescue.exception.InvalidInputException;

public class Bird extends Animal {
    public Bird(int count) throws InvalidInputException {
        super(AnimalType.BIRD, count);
    }

    @Override
    public int handlingRisk() {
        return 5;
    }
}