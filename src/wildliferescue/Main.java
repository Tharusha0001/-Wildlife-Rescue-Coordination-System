package wildliferescue;

import wildliferescue.exception.DataFileException;
import wildliferescue.exception.InvalidInputException;
import wildliferescue.exception.RescueException;
import wildliferescue.model.AnimalType;
import wildliferescue.model.Condition;
import wildliferescue.model.RescueIncident;
import wildliferescue.model.RescueTeam;
import wildliferescue.service.ConcurrentProcessor;
import wildliferescue.service.IncidentManager;
import wildliferescue.util.AppLogger;
import wildliferescue.util.InputReader;

import java.io.File;
import java.util.List;
import java.util.Map;

public class Main {
    private final IncidentManager manager = new IncidentManager();
    private final ConcurrentProcessor processor = new ConcurrentProcessor(manager);
    private final InputReader input = new InputReader();

    public static void main(String[] args) {
        new Main().start();     // an object is created, so the menu methods do not need to be static
    }

    private void start() {
        System.out.println("==============================================");
        System.out.println("  URBAN WILDLIFE RESCUE COORDINATION SYSTEM");
        System.out.println("==============================================");
        try {
            manager.loadData();
            System.out.println("Data folder: " + new File(manager.getDataFolder()).getAbsolutePath());
            System.out.println("Loaded " + manager.getAllIncidents().size() + " incident(s) and "
                    + manager.getAllTeams().size() + " team(s).");
        } catch (DataFileException e) {
            System.out.println("Error loading data: " + e.getMessage());
            AppLogger.error("Error loading data: " + e.getMessage());
        }

        while (true) {
            System.out.println("\n--- MAIN MENU: who are you? ---");
            System.out.println("1. Reporter");
            System.out.println("2. Rescue Coordinator");
            System.out.println("3. Rescue Team");
            System.out.println("0. Exit");
            int choice = input.readInt("Choose an option: ", 0, 3);
            switch (choice) {
                case 1 -> reporterMenu();
                case 2 -> coordinatorMenu();
                case 3 -> rescueTeamMenu();
                default -> {
                    AppLogger.info("Application closed");
                    System.out.println("Goodbye.");
                    return;
                }
            }
        }
    }

    private void reporterMenu() {
        System.out.println("\n--- REPORTER ---");
        reportIncident();
    }

    /** Report Incident (includes Assess Incident Priority inside IncidentManager). */
    private void reportIncident() {
        System.out.println("Enter the incident details.");
        String type = readValidAnimalType();
        int count = input.readInt("Number of animals (1-100): ", 1, 100);
        String condition = readValidCondition();
        String location = input.readText("Approximate location: ");
        boolean danger = input.readYesNo("Is the animal in immediate danger?");
        List<String> requirements = input.readList(
                "Special requirements, comma separated (e.g. climbing equipment, animal carrier) or blank: ", true);
        String contact = input.readText("Reporter contact details (name / phone): ");
        try {
            RescueIncident incident = manager.reportIncident(type, count, condition, location, danger,
                    requirements, contact);
            System.out.println("Incident reported. ID: " + incident.getIncidentId()
                    + " | Priority: " + incident.getPriority() + " (score " + incident.getPriorityScore() + ")");
        } catch (RescueException e) {
            System.out.println("Could not report incident: " + e.getMessage());
        }
    }

    private String readValidAnimalType() {
        while (true) {
            String text = input.readText("Animal type (BIRD, REPTILE, MAMMAL): ");
            try {
                return AnimalType.parse(text).getName();
            } catch (InvalidInputException e) {
                System.out.println("  " + e.getMessage());
            }
        }
    }

    private String readValidCondition() {
        while (true) {
            String text = input.readText("Condition (INJURED, TRAPPED, DISPLACED, ABANDONED): ");
            try {
                return Condition.parse(text).getName();
            } catch (InvalidInputException e) {
                System.out.println("  " + e.getMessage());
            }
        }
    }

    // ================================================================ Rescue Coordinator

    private void coordinatorMenu() {
        while (true) {
            System.out.println("\n--- RESCUE COORDINATOR ---");
            System.out.println("1. View incidents (Critical first)");
            System.out.println("2. View one incident");
            System.out.println("3. Search available teams for an incident");
            System.out.println("4. Assign rescue team");
            System.out.println("5. Register rescue team");
            System.out.println("6. Update incident status");
            System.out.println("7. Generate rescue report");
            System.out.println("8. Process incoming reports file (multi-threaded)");
            System.out.println("9. Recalculate all priorities (multi-threaded)");
            System.out.println("10. Find teams for all unassigned incidents (multi-threaded)");
            System.out.println("11. View all teams");
            System.out.println("0. Back");
            int choice = input.readInt("Choose an option: ", 0, 11);
            switch (choice) {
                case 1 -> printIncidents(manager.getIncidentsByPriority());
                case 2 -> viewIncident();
                case 3 -> searchAvailableTeams();
                case 4 -> assignRescueTeam();
                case 5 -> registerRescueTeam();
                case 6 -> updateIncidentStatus(null);
                case 7 -> generateRescueReport();
                case 8 -> processIncomingReports();
                case 9 -> recalculatePriorities();
                case 10 -> searchTeamsForAllPending();
                case 11 -> printTeams(manager.getAllTeams());
                default -> {
                    return;
                }
            }
        }
    }

    private void viewIncident() {
        String id = input.readText("Incident ID: ");
        try {
            System.out.println(manager.viewIncident(id));
        } catch (InvalidInputException e) {
            System.out.println(e.getMessage());
        }
    }

    private void searchAvailableTeams() {
        String id = input.readText("Incident ID: ");
        try {
            List<RescueTeam> suitable = manager.searchAvailableTeams(id);
            if (suitable.isEmpty()) {
                System.out.println("No suitable team is available for " + id + ".");
            } else {
                System.out.println("Suitable teams (least busy first):");
                printTeams(suitable);
            }
        } catch (InvalidInputException e) {
            System.out.println(e.getMessage());
        }
    }

    private void assignRescueTeam() {
        List<RescueIncident> waiting = manager.getUnassignedIncidents();
        if (waiting.isEmpty()) {
            System.out.println("There are no incidents waiting for a team.");
            return;
        }
        System.out.println("Incidents waiting for a team (Critical first):");
        printIncidents(waiting);
        String incidentId = input.readText("Incident ID to assign: ");
        try {
            List<RescueTeam> suitable = manager.searchAvailableTeams(incidentId);   // <<include>>
            if (suitable.isEmpty()) {
                manager.setPendingAssignment(incidentId);                          // <<extend>>
                System.out.println("No suitable team is available. Incident " + incidentId
                        + " is now PENDING_ASSIGNMENT.");
                return;
            }
            System.out.println("Suitable teams (least busy first):");
            printTeams(suitable);
            String teamId = input.readText("Team ID to assign: ");
            manager.assignRescueTeam(incidentId, teamId);
            System.out.println("Team " + teamId.toUpperCase() + " assigned to " + incidentId.toUpperCase() + ".");
        } catch (RescueException e) {
            System.out.println("Assignment failed: " + e.getMessage());
        }
    }

    private void registerRescueTeam() {
        String teamId = input.readText("Team ID (e.g. T05): ");
        List<String> members = input.readList("Team members, comma separated: ", false);
        List<String> categories = input.readList("Animal categories, comma separated (BIRD, REPTILE, MAMMAL): ", false);
        List<String> skills = input.readList("Rescue skills, comma separated (or blank): ", true);
        List<String> equipment = input.readList("Equipment, comma separated (or blank): ", true);
        int max = input.readInt("Maximum simultaneous incidents (1-10): ", 1, 10);
        try {
            RescueTeam team = manager.registerRescueTeam(teamId, members, categories, skills, equipment, max);
            System.out.println("Team registered: " + team.getTeamId());
        } catch (RescueException e) {
            System.out.println("Could not register team: " + e.getMessage());
        }
    }

    private void updateIncidentStatus(String teamId) {
        String incidentId = input.readText("Incident ID: ");
        String status = input.readChoice("New status", "IN_PROGRESS", "COMPLETED");
        try {
            manager.updateIncidentStatus(incidentId, status, teamId);
            System.out.println("Incident " + incidentId.toUpperCase() + " is now " + status + ".");
        } catch (RescueException e) {
            System.out.println("Could not update status: " + e.getMessage());
        }
    }

    private void generateRescueReport() {
        try {
            String path = manager.generateRescueReport();
            System.out.println("Report saved to " + path);
        } catch (DataFileException e) {
            System.out.println("Could not generate report: " + e.getMessage());
        }
    }

    private void processIncomingReports() {
        try {
            List<String> results = processor.processIncomingReports();
            if (results.isEmpty()) {
                System.out.println("No incoming reports to process.");
            }
            results.forEach(System.out::println);
        } catch (DataFileException e) {
            System.out.println("Could not process incoming reports: " + e.getMessage());
        }
    }

    private void recalculatePriorities() {
        processor.assessAllPriorities().forEach(System.out::println);
    }

    private void searchTeamsForAllPending() {
        Map<RescueIncident, List<RescueTeam>> results = processor.searchTeamsForPendingIncidents();
        if (results.isEmpty()) {
            System.out.println("There are no incidents waiting for a team.");
            return;
        }
        System.out.println("\nSuggested teams:");
        for (Map.Entry<RescueIncident, List<RescueTeam>> entry : results.entrySet()) {
            StringBuilder ids = new StringBuilder();
            for (RescueTeam t : entry.getValue()) {
                ids.append(t.getTeamId()).append(" ");
            }
            String suggestion = ids.length() == 0 ? "none available" : ids.toString().trim();
            System.out.println(entry.getKey().getIncidentId() + " [" + entry.getKey().getPriority() + "] -> "
                    + suggestion);
        }
    }
// Rescue Team

    private void rescueTeamMenu() {
        String teamId = input.readText("Enter your team ID: ");
        RescueTeam team = manager.findTeam(teamId);
        if (team == null) {
            System.out.println("No team found with ID " + teamId);
            return;
        }
        while (true) {
            System.out.println("\n--- RESCUE TEAM " + team.getTeamId() + " (" + team.getStatus() + ", load "
                    + team.getCurrentLoad() + "/" + team.getMaxIncidents() + ") ---");
            System.out.println("1. View my incidents");
            System.out.println("2. View one incident");
            System.out.println("3. Update incident status");
            System.out.println("4. Update team availability");
            System.out.println("0. Back");
            int choice = input.readInt("Choose an option: ", 0, 4);
            switch (choice) {
                case 1 -> printIncidents(manager.getIncidentsForTeam(team.getTeamId()));
                case 2 -> viewIncident();
                case 3 -> updateIncidentStatus(team.getTeamId());
                case 4 -> updateTeamAvailability(team.getTeamId());
                default -> {
                    return;
                }
            }
        }
    }

    private void updateTeamAvailability(String teamId) {
        String status = input.readChoice("New availability", "AVAILABLE", "UNAVAILABLE");
        try {
            manager.updateTeamAvailability(teamId, status);
            System.out.println("Team " + teamId + " is now " + status + ".");
        } catch (RescueException e) {
            System.out.println("Could not update availability: " + e.getMessage());
        }
    }

    //output helpers

    private void printIncidents(List<RescueIncident> list) {
        if (list.isEmpty()) {
            System.out.println("No incidents to show.");
            return;
        }
        for (RescueIncident i : list) {
            System.out.println("  " + i);
        }
    }

    private void printTeams(List<RescueTeam> list) {
        if (list.isEmpty()) {
            System.out.println("No teams to show.");
            return;
        }
        for (RescueTeam t : list) {
            System.out.println("  " + t);
        }
    }
}