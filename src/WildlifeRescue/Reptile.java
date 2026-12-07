package WildlifeRescue;

public class Reptile extends Animal {
    public Reptile(int count) throws InvalidInputEx{
        super(AnimalType.REPTILE, count);
    }

    @Override
    public int handlingRisk() {
        return 15;   // reptiles (e.g. snakes) are riskier to handle
    }
}