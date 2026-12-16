package wildliferescue.util;

import wildliferescue.exception.DataFileException;
import wildliferescue.exception.RescueException;
import wildliferescue.model.Animal;
import wildliferescue.model.AnimalType;
import wildliferescue.model.Condition;
import wildliferescue.model.Equipment;
import wildliferescue.model.IncidentStatus;
import wildliferescue.model.PriorityLevel;
import wildliferescue.model.Reportable;
import wildliferescue.model.RescueIncident;
import wildliferescue.model.RescueTeam;
import wildliferescue.model.TeamStatus;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/** Reads and writes all CSV files and the rescue report. */
public class FileManager {
    private final String dataDir;
    private final String incidentFile;
    private final String teamFile;
    private final String reportFile;
    private final String incomingFile;
    private static final String INCOMING_HEADER =
            "animalType,count,condition,location,danger,requirements,reporter";

    private static final String INCIDENT_HEADER =
            "incidentId,animalType,count,condition,location,danger,requirements,reporter,score,priority,status,teamId";
    private static final String TEAM_HEADER =
            "teamId,members,categories,skills,equipment,status,maxIncidents,currentLoad";

    /** Uses the default "data" folder in the project root. */
    public FileManager() {
        this("data");
    }

    /** Uses another folder (the JUnit tests use a temporary folder). */
    public FileManager(String dataDir) {
        this.dataDir = dataDir;
        this.incidentFile = dataDir + "/incidents.csv";
        this.teamFile = dataDir + "/teams.csv";
        this.reportFile = dataDir + "/rescue_report.txt";
        this.incomingFile = dataDir + "/incoming_reports.csv";
    }

    public String getDataDir() {
        return dataDir;
    }

    /** Splits a ';'-separated CSV cell into a list, ignoring blank parts. */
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
    /** Reads "true" or "false" only; any other value (e.g. "yes") is invalid CSV data. */
    public static boolean parseBoolean(String text) throws DataFileException {
        String value = text.trim().toLowerCase();
        if (value.equals("true")) {
            return true;
        }
        if (value.equals("false")) {
            return false;
        }
        throw new DataFileException("Invalid danger value '" + text.trim() + "' (use true or false)");
    }
    //Load

    public List<RescueTeam> loadTeams() throws DataFileException {
        List<RescueTeam> teams = new ArrayList<>();
        File file = new File(teamFile);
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
                } catch (RescueException e) {
                    skipLine("teams.csv", lineNumber, e.getMessage());
                } catch (NumberFormatException e) {
                    skipLine("teams.csv", lineNumber, "invalid number");
                }
            }
        } catch (IOException e) {
            throw new DataFileException("Cannot read " + teamFile + ": " + e.getMessage());
        }
        return teams;
    }

    /** Invalid CSV line: shown to the user, logged, and skipped so the rest of the file still loads. */
    private void skipLine(String fileName, int lineNumber, String reason) {
        String message = "Skipping " + fileName + " line " + lineNumber + ": " + reason;
        System.out.println(message);
        AppLogger.warning(message);
    }

    private RescueTeam parseTeam(String line) throws RescueException{
        String[] c = line.split(",", -1);
        if (c.length != 8) {
            throw new DataFileException("Expected 8 columns but found " + c.length);
        }
        List<AnimalType> categories = new ArrayList<>();
        for (String s : split(c[2])) {
            categories.add(AnimalType.parse(s));
        }
        return new RescueTeam(c[0].trim().toUpperCase(), split(c[1]), categories,
                split(c[3]), split(c[4]), TeamStatus.parse(c[5]),
                Integer.parseInt(c[6].trim()), Integer.parseInt(c[7].trim()));
    }

    public List<RescueIncident> loadIncidents() throws DataFileException {
        List<RescueIncident> incidents = new ArrayList<>();
        File file = new File(incidentFile);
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
                } catch (RescueException e) {
                    skipLine("incidents.csv", lineNumber, e.getMessage());
                } catch (NumberFormatException e) {
                    skipLine("incidents.csv", lineNumber, "invalid number");
                }
            }
        } catch (IOException e) {
            throw new DataFileException("Cannot read " + incidentFile + ": " + e.getMessage());
        }
        return incidents;
    }

    private RescueIncident parseIncident(String line) throws RescueException {
        String[] c = line.split(",", -1);
        if (c.length != 12) {
            throw new DataFileException("Expected 12 columns but found " + c.length);
        }
        Animal animal = Animal.create(c[1], Integer.parseInt(c[2].trim()));
        RescueIncident incident = new RescueIncident(c[0].trim().toUpperCase(), animal,
                Condition.parse(c[3]), c[4], parseBoolean(c[5]),
                split(c[6]), c[7]);
        incident.setPriorityScore(Integer.parseInt(c[8].trim()));
        incident.setPriority(PriorityLevel.parse(c[9]));
        incident.setStatus(IncidentStatus.parse(c[10]));
        incident.setAssignedTeamId(c[11].trim());
        return incident;
    }

    /**
     * Reads new reports waiting in incoming_reports.csv (used for concurrent processing).
     * Each row: animalType,count,condition,location,danger,requirements,reporter
     */
    public List<String[]> loadIncomingReports() throws DataFileException {
        List<String[]> rows = new ArrayList<>();
        File file = new File(incomingFile);
        if (!file.exists()) {
            return rows;
        }
        try (BufferedReader reader = new BufferedReader(new FileReader(file))) {
            String line;
            int lineNumber = 0;
            while ((line = reader.readLine()) != null) {
                lineNumber++;
                if (lineNumber == 1 || line.trim().isEmpty()) {
                    continue;
                }
                rows.add(line.split(",", -1));
            }
        } catch (IOException e) {
            throw new DataFileException("Cannot read " + incomingFile + ": " + e.getMessage());
        }
        return rows;
    }

    /** Empties incoming_reports.csv after processing so reports are not imported twice. */
    public void clearIncomingReports() throws DataFileException {
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(incomingFile))) {
            writer.write(INCOMING_HEADER);
            writer.newLine();
        } catch (IOException e) {
            throw new DataFileException("Cannot write " + incomingFile + ": " + e.getMessage());
        }
    }

    //Save

    public void saveIncidents(List<RescueIncident> incidents) throws DataFileException {
        new File(dataDir).mkdirs();
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(incidentFile))) {
            writer.write(INCIDENT_HEADER);
            writer.newLine();
            for (RescueIncident i : incidents) {
                String[] columns = {
                        i.getIncidentId(),
                        i.getAnimal().getType().getName(),
                        String.valueOf(i.getAnimal().getCount()),
                        i.getCondition().getName(),
                        i.getLocation(),
                        String.valueOf(i.isImmediateDanger()),
                        String.join(";", i.getSpecialRequirements()),
                        i.getReporterContact(),
                        String.valueOf(i.getPriorityScore()),
                        i.getPriority().getName(),
                        i.getStatus().getName(),
                        i.getAssignedTeamId()};
                writer.write(String.join(",", columns));
                writer.newLine();
            }
        } catch (IOException e) {
            throw new DataFileException("Cannot write " + incidentFile + ": " + e.getMessage());
        }
    }

    public void saveTeams(List<RescueTeam> teams) throws DataFileException {
        new File(dataDir).mkdirs();
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(teamFile))) {
            writer.write(TEAM_HEADER);
            writer.newLine();
            for (RescueTeam t : teams) {
                List<String> categoryNames = new ArrayList<>();
                for (AnimalType a : t.getCategories()) {
                    categoryNames.add(a.getName());
                }
                List<String> equipmentNames = new ArrayList<>();
                for (Equipment e : t.getEquipment()) {
                    equipmentNames.add(e.getName());
                }
                String[] columns = {
                        t.getTeamId(),
                        String.join(";", t.getMembers()),
                        String.join(";", categoryNames),
                        String.join(";", t.getSkills()),
                        String.join(";", equipmentNames),
                        t.getStatus().getName(),
                        String.valueOf(t.getMaxIncidents()),
                        String.valueOf(t.getCurrentLoad())};
                writer.write(String.join(",", columns));
                writer.newLine();
            }
        } catch (IOException e) {
            throw new DataFileException("Cannot write " + teamFile + ": " + e.getMessage());
        }
    }

    /**
     * Writes the rescue report. Every section is a list of Reportable objects, so incidents
     * and teams are written by the same method (polymorphism through the Reportable interface).
     */
    public String writeReport(List<RescueIncident> completed, List<RescueIncident> notCompleted,
                              List<RescueTeam> teams) throws DataFileException {
        new File(dataDir).mkdirs();
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(reportFile))) {
            writer.write("URBAN WILDLIFE RESCUE REPORT - " + new Date());
            writer.newLine();
            writeSection(writer, "COMPLETED INCIDENTS", completed);
            writeSection(writer, "PENDING / IN PROGRESS INCIDENTS", notCompleted);
            writeSection(writer, "RESCUE TEAMS", teams);
        } catch (IOException e) {
            throw new DataFileException("Cannot write report: " + e.getMessage());
        }
        return reportFile;
    }

    private void writeSection(BufferedWriter writer, String title, List<? extends Reportable> items)
            throws IOException {
        writer.newLine();
        writer.write("=== " + title + " (" + items.size() + ") ===");
        writer.newLine();
        if (items.isEmpty()) {
            writer.write("  none");
            writer.newLine();
        }
        for (Reportable item : items) {
            writer.write("  " + item.toReportLine());
            writer.newLine();
        }
    }
}