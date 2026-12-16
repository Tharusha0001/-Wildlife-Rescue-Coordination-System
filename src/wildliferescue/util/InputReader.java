package wildliferescue.util;

import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

public class InputReader {
    private final Scanner scanner = new Scanner(System.in);

    public String readText(String prompt) {
        while (true) {
            System.out.print(prompt);
            String text = scanner.nextLine().trim();
            if (!text.isEmpty()) {
                return text.replace(",", " ");
            }
            System.out.println("  This field cannot be empty.");
        }
    }

    public int readInt(String prompt, int min, int max) {
        while (true) {
            System.out.print(prompt);
            String text = scanner.nextLine().trim();
            try {
                int value = Integer.parseInt(text);
                if (value >= min && value <= max) {
                    return value;
                }
            } catch (NumberFormatException e) {
                // handled below
            }
            System.out.println("  Please enter a number from " + min + " to " + max + ".");
        }
    }

    /** Reads Y or N. */
    public boolean readYesNo(String prompt) {
        while (true) {
            System.out.print(prompt + " (Y/N): ");
            String text = scanner.nextLine().trim().toUpperCase();
            if (text.equals("Y") || text.equals("YES")) {
                return true;
            }
            if (text.equals("N") || text.equals("NO")) {
                return false;
            }
            System.out.println("  Please enter Y or N.");
        }
    }

    public List<String> readList(String prompt, boolean optional) {
        while (true) {
            System.out.print(prompt);
            List<String> items = new ArrayList<>();
            for (String part : scanner.nextLine().split(",")) {
                String item = part.trim().replace(";", " ");
                if (!item.isEmpty()) {
                    items.add(item);
                }
            }
            if (optional || !items.isEmpty()) {
                return items;
            }
            System.out.println("  Please enter at least one value.");
        }
    }

    public String readChoice(String prompt, String... choices) {
        while (true) {
            System.out.print(prompt + " " + String.join("/", choices) + ": ");
            String text = scanner.nextLine().trim().toUpperCase();
            for (String choice : choices) {
                if (choice.equals(text)) {
                    return choice;
                }
            }
            System.out.println("  Invalid choice. Options: " + String.join(", ", choices));
        }
    }
}