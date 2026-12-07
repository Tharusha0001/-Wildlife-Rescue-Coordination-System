package WildlifeRescue;

public class Bird extends Animal {
    public Bird(int count) throws InvalidInputEx {
        super(AnimalType.BIRD, count);
    }

    @Override
    public int handlingRisk() {
        return 5;
    }
}