package wildliferescue;

public class Mammal extends Animal {
    public Mammal(int count) throws InvalidInputException {
        super(AnimalType.MAMMAL, count);
    }

    @Override
    public int handlingRisk() {
        return 10;
    }
}