package wildliferescue.model;
public abstract class Label {
    private final String name;
    private final int rank;

    protected Label(String name, int rank) {
        this.name = name;
        this.rank = rank;
    }

    public String getName() {
        return name;
    }

    public int getRank() {
        return rank;
    }
    
    protected static Label find(Label[] all, String text) {
        if (text == null) {
            return null;
        }
        String wanted = text.trim().toUpperCase();
        for (Label value : all) {
            if (value.name.equals(wanted)) {
                return value;
            }
        }
        return null;
    }

    @Override
    public String toString() {
        return name;
    }
}