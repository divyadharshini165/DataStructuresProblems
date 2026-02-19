import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class SocialMediaUsernameChecker {

    // Stores username -> userId
    private final Map<String, Integer> usernameMap;

    // Stores username attempt frequency
    private final Map<String, Integer> attemptFrequency;

    public SocialMediaUsernameChecker() {
        // ConcurrentHashMap for handling multiple requests safely
        usernameMap = new ConcurrentHashMap<>();
        attemptFrequency = new ConcurrentHashMap<>();
    }

    // Register a user
    public void registerUser(String username, int userId) {
        usernameMap.put(username.toLowerCase(), userId);
    }

    // Check availability in O(1)
    public boolean checkAvailability(String username) {
        username = username.toLowerCase();

        // Track attempt frequency
        attemptFrequency.put(username,
                attemptFrequency.getOrDefault(username, 0) + 1);

        return !usernameMap.containsKey(username);
    }

    // Suggest alternatives
    public List<String> suggestAlternatives(String username) {
        List<String> suggestions = new ArrayList<>();
        username = username.toLowerCase();

        for (int i = 1; i <= 3; i++) {
            String suggestion = username + i;
            if (!usernameMap.containsKey(suggestion)) {
                suggestions.add(suggestion);
            }
        }

        String dotted = username.replace("_", ".");
        if (!usernameMap.containsKey(dotted)) {
            suggestions.add(dotted);
        }

        return suggestions;
    }

    // Get most attempted username
    public String getMostAttempted() {
        String mostAttempted = null;
        int max = 0;

        for (Map.Entry<String, Integer> entry : attemptFrequency.entrySet()) {
            if (entry.getValue() > max) {
                max = entry.getValue();
                mostAttempted = entry.getKey();
            }
        }

        return mostAttempted + " (" + max + " attempts)";
    }

    // Main method for testing
    public static void main(String[] args) {
        SocialMediaUsernameChecker checker = new SocialMediaUsernameChecker();

        // Pre-registered users
        checker.registerUser("john_doe", 1);
        checker.registerUser("admin", 2);

        System.out.println("Check john_doe: "
                + checker.checkAvailability("john_doe"));

        System.out.println("Check jane_smith: "
                + checker.checkAvailability("jane_smith"));

        System.out.println("Suggestions for john_doe: "
                + checker.suggestAlternatives("john_doe"));

        // Simulate multiple attempts
        checker.checkAvailability("admin");
        checker.checkAvailability("admin");
        checker.checkAvailability("admin");

        System.out.println("Most attempted: "
                + checker.getMostAttempted());
    }
}
