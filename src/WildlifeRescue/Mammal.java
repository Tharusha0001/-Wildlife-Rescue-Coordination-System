package WildlifeRescue;

public class Mammal extends Animal {
    public Mammal(int count) throws InvalidInputEx{
        super(AnimalType.MAMMAL, count);
    }

    @Override
    public int handlingRisk() {
        return 10;
    }
}