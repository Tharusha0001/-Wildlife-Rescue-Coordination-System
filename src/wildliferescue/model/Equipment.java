package wildliferescue.model;

public class Equipment {
    private final String name;

    public Equipment(String name) {
        this.name = name.trim().toLowerCase();
    }

    public String getName() {
        return name;
    }

    @Override
    public String toString() {
        return name;
    }
}