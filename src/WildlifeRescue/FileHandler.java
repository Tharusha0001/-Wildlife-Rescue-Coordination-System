package WildlifeRescue;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

public class FileHandler {
    private static final String DATA_DIR = "data";
    private static final String INCIDENT_FILE = DATA_DIR + "/incidents.csv";
    private static final String TEAM_FILE = DATA_DIR + "/teams.csv";
    private static final String REPORT_FILE = DATA_DIR + "/rescue_report.txt";

    private static final String INCIDENT_HEADER =
            "incidentId,animalType,count,condition,location,danger,requirements,reporter,score,priority,status,teamId";
    private static final String TEAM_HEADER =
            "teamId,members,categories,skills,equipment,status,maxIncidents,currentLoad";

    public static List<String> split(String text) {
        List<String> result = new ArrayList<>();
        if (text == null || text.trim().isEmpty()) {
            return result;
        }
        for (String part : text.split(";")) {
            if (!part.trim().isEmpty()) {
                result.add(part.trim());
            }
        }
        return result;
    }

    //Load

    public List<RescueTeam> loadTeams() throws DataFileEx {
        List<RescueTeam> teams = new ArrayList<>();
        File file = new File(TEAM_FILE);
        if (!file.exists()) {
            return teams;                       // no file yet = no teams
        }
        try (BufferedReader reader = new BufferedReader(new FileReader(file))) {
            String line;
            int lineNumber = 0;
            while ((line = reader.readLine()) != null) {
                lineNumber++;
                if (lineNumber == 1 || line.trim().isEmpty()) {
                    continue;                   // skip header and blank lines
                }
                try {
                    teams.add(parseTeam(line));
                } catch (RescueEx e) {
                    System.out.println("Skipping teams.csv line " + lineNumber + ": " + e.getMessage());
                } catch (NumberFormatException e) {
                    System.out.println("Skipping teams.csv line " + lineNumber + ": invalid number");
                }
            }
        } catch (IOException e) {
            throw new DataFileEx("Cannot read " + TEAM_FILE + ": " + e.getMessage());
        }
        return teams;
    }

    private RescueTeam parseTeam(String line) throws RescueEx{
        String[] c = line.split(",", -1);
        if (c.length != 8) {
            throw new DataFileEx("Expected 8 columns but found " + c.length);
        }
        List<AnimalType> categories = new ArrayList<>();
        for (String s : split(c[2])) {
            categories.add(AnimalType.parse(s));
        }
        return new RescueTeam(c[0].trim().toUpperCase(), split(c[1]), categories,
                split(c[3]), split(c[4]), TeamStatus.parse(c[5]),
                Integer.parseInt(c[6].trim()), Integer.parseInt(c[7].trim()));
    }

    public List<RescueIncident> loadIncidents() throws DataFileEx {
        List<RescueIncident> incidents = new ArrayList<>();
        File file = new File(INCIDENT_FILE);
        if (!file.exists()) {
            return incidents;
        }
        try (BufferedReader reader = new BufferedReader(new FileReader(file))) {
            String line;
            int lineNumber = 0;
            while ((line = reader.readLine()) != null) {
                lineNumber++;
                if (lineNumber == 1 || line.trim().isEmpty()) {
                    continue;
                }
                try {
                    incidents.add(parseIncident(line));
                } catch (RescueEx e) {
                    System.out.println("Skipping incidents.csv line " + lineNumber + ": " + e.getMessage());
                } catch (NumberFormatException e) {
                    System.out.println("Skipping incidents.csv line " + lineNumber + ": invalid number");
                }
            }
        } catch (IOException e) {
            throw new DataFileEx("Cannot read " + INCIDENT_FILE + ": " + e.getMessage());
        }
        return incidents;
    }

    private RescueIncident parseIncident(String line) throws RescueEx {
        String[] c = line.split(",", -1);
        if (c.length != 12) {
            throw new DataFileEx("Expected 12 columns but found " + c.length);
        }
        Animal animal = Animal.create(c[1], Integer.parseInt(c[2].trim()));
        RescueIncident incident = new RescueIncident(c[0].trim().toUpperCase(), animal,
                Condition.parse(c[3]), c[4], Boolean.parseBoolean(c[5].trim()),
                split(c[6]), c[7]);
        incident.setPriorityScore(Integer.parseInt(c[8].trim()));
        incident.setPriority(PriorityLevel.parse(c[9]));
        incident.setStatus(IncidentStatus.parse(c[10]));
        incident.setAssignedTeamId(c[11].trim());
        return incident;
    }
}

