package wildliferescue;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

public class IncidentManager {
    private final List<RescueIncident> incidents = new ArrayList<>();
    private final List<RescueTeam> teams = new ArrayList<>();
    private final FileManager fileManager;
    private final PriorityCalculator priorityCalculator = new PriorityCalculator();
    private final TeamMatcher teamMatcher = new TeamMatcher();
    private final AtomicInteger nextIncidentNumber = new AtomicInteger(1);


    public IncidentManager() {
        this(new FileManager());
    }


    public IncidentManager(FileManager fileManager) {
        this.fileManager = fileManager;
        AppLogger.setLogFile(fileManager.getDataDir() + "/system.log");
    }


    public synchronized void loadData() throws DataFileException {
        for (RescueTeam team : fileManager.loadTeams()) {
            try {
                addTeam(team);
            } catch (DuplicateDataException e) {
                System.out.println("Skipping team: " + e.getMessage());
                AppLogger.warning("Skipping team: " + e.getMessage());
            }
        }
        for (RescueIncident incident : fileManager.loadIncidents()) {
            try {
                addIncident(incident);
            } catch (DuplicateDataException e) {
                System.out.println("Skipping incident: " + e.getMessage());
                AppLogger.warning("Skipping incident: " + e.getMessage());
            }
        }
        AppLogger.info("Loaded " + incidents.size() + " incidents and " + teams.size() + " teams");
    }

    //Report Incident

    public RescueIncident reportIncident(String animalType, int count, String condition,
                                         String location, boolean immediateDanger,
                                         List<String> requirements, String reporterContact)
            throws RescueException {
        RescueIncident incident;
        try {
            Animal animal = Animal.create(animalType, count);
            Condition parsedCondition = Condition.parse(condition);
            if (location == null || location.trim().isEmpty()) {
                throw new InvalidInputException("Location is missing.");
            }
            if (reporterContact == null || reporterContact.trim().isEmpty()) {
                throw new InvalidInputException("Reporter contact details are missing.");
            }
            incident = new RescueIncident(generateIncidentId(), animal, parsedCondition,
                    location, immediateDanger, requirements, reporterContact);
        } catch (RescueException e) {
            throw logged(e);
        }

        assessIncidentPriority(incident);

        synchronized (this) {
            addIncident(incident);
            fileManager.saveIncidents(incidents);
        }
        AppLogger.info("Reported " + incident.getIncidentId() + " (" + incident.getPriority() + ")");
        return incident;
    }

    //Assess Incident Priority
    public void assessIncidentPriority(RescueIncident incident) throws InvalidInputException {
        priorityCalculator.assess(incident);
    }

    //View Incident

    public synchronized RescueIncident viewIncident(String incidentId) throws InvalidInputException {
        RescueIncident incident = findIncident(incidentId);
        if (incident == null) {
            throw new InvalidInputException("No incident found with ID " + incidentId);
        }
        return incident;
    }


    public synchronized List<RescueIncident> getIncidentsByPriority() {
        List<RescueIncident> sorted = new ArrayList<>(incidents);
        Collections.sort(sorted);
        return sorted;
    }


    public synchronized List<RescueIncident> getIncidentsForTeam(String teamId) {
        List<RescueIncident> result = new ArrayList<>();
        for (RescueIncident i : getIncidentsByPriority()) {
            if (i.getAssignedTeamId().equalsIgnoreCase(teamId)) {
                result.add(i);
            }
        }
        return result;
    }

    public synchronized List<RescueIncident> getUnassignedIncidents() {
        List<RescueIncident> result = new ArrayList<>();
        for (RescueIncident i : getIncidentsByPriority()) {
            if (i.getStatus().isWaitingForTeam()) {
                result.add(i);
            }
        }
        return result;
    }

    public synchronized List<RescueIncident> getAllIncidents() {
        return new ArrayList<>(incidents);
    }

    public synchronized List<RescueTeam> getAllTeams() {
        return new ArrayList<>(teams);
    }

    //Register Rescue Team

    public synchronized RescueTeam registerRescueTeam(String teamId, List<String> members,
                                                      List<String> categoryNames, List<String> skills,
                                                      List<String> equipment, int maxIncidents)
            throws RescueException {
        String id = teamId.trim().toUpperCase();
        if (!id.matches("[A-Z0-9-]+")) {
            throw logged(new InvalidInputException(
                    "Invalid team ID '" + teamId + "'. Use letters, numbers and '-' only."));
        }
        List<AnimalType> categories = new ArrayList<>();
        for (String name : categoryNames) {
            categories.add(AnimalType.parse(name));
        }
        RescueTeam team = new RescueTeam(id, members, categories, skills, equipment,
                TeamStatus.AVAILABLE, maxIncidents, 0);
        addTeam(team);
        fileManager.saveTeams(teams);
        AppLogger.info("Registered team " + id);
        return team;
    }

    // search Available Teams

    public synchronized List<RescueTeam> searchAvailableTeams(String incidentId) throws InvalidInputException {
        return teamMatcher.findSuitable(viewIncident(incidentId), teams);
    }

    //Assign Rescue Team

    public synchronized void assignRescueTeam(String incidentId, String teamId) throws RescueException {
        RescueIncident incident = viewIncident(incidentId);
        if (!incident.getStatus().isWaitingForTeam()) {
            throw logged(new TeamAssignmentException(
                    "Incident " + incident.getIncidentId() + " is already " + incident.getStatus() + "."));
        }
        RescueTeam team = findTeam(teamId);
        if (team == null) {
            throw logged(new InvalidInputException("No team found with ID " + teamId));
        }
        if (!team.isAvailable()) {
            throw logged(new TeamAssignmentException("Team " + team.getTeamId() + " is not available (status "
                    + team.getStatus() + ", load " + team.getCurrentLoad() + "/" + team.getMaxIncidents() + ")."));
        }
        if (!team.canHandle(incident.getAnimal().getType())) {
            throw logged(new TeamAssignmentException("Team " + team.getTeamId() + " cannot handle "
                    + incident.getAnimal().getType() + " rescues."));
        }
        List<String> missing = team.missingRequirements(incident.getSpecialRequirements());
        if (!missing.isEmpty()) {
            throw logged(new TeamAssignmentException("Team " + team.getTeamId()
                    + " does not have the required equipment/skills: " + missing));
        }

        team.assign();
        incident.setAssignedTeamId(team.getTeamId());
        incident.setStatus(IncidentStatus.ASSIGNED);
        fileManager.saveIncidents(incidents);
        fileManager.saveTeams(teams);
        AppLogger.info("Assigned team " + team.getTeamId() + " to " + incident.getIncidentId());
    }

    //Set Pending Assignment

    public synchronized void setPendingAssignment(String incidentId) throws RescueException {
        RescueIncident incident = viewIncident(incidentId);
        incident.setStatus(IncidentStatus.PENDING_ASSIGNMENT);
        fileManager.saveIncidents(incidents);
        AppLogger.info(incident.getIncidentId() + " set to PENDING_ASSIGNMENT (no suitable team)");
    }

    //Update Incident Status

    public synchronized void updateIncidentStatus(String incidentId, String newStatusText, String teamId)
            throws RescueException {
        RescueIncident incident = viewIncident(incidentId);
        IncidentStatus newStatus = IncidentStatus.parse(newStatusText);

        if (teamId != null && !incident.getAssignedTeamId().equalsIgnoreCase(teamId)) {
            throw logged(new InvalidInputException(
                    "Incident " + incident.getIncidentId() + " is not assigned to team " + teamId + "."));
        }
        if (!incident.getStatus().canMoveTo(newStatus)) {
            throw logged(new InvalidInputException(
                    "Cannot change status from " + incident.getStatus() + " to " + newStatus + "."));
        }

        incident.setStatus(newStatus);
        if (newStatus == IncidentStatus.COMPLETED) {
            RescueTeam team = findTeam(incident.getAssignedTeamId());
            if (team != null) {
                team.release();
                fileManager.saveTeams(teams);
            }
        }
        fileManager.saveIncidents(incidents);
        AppLogger.info(incident.getIncidentId() + " status changed to " + newStatus);
    }

    //Update Team Availability

    public synchronized void updateTeamAvailability(String teamId, String newStatusText) throws RescueException {
        RescueTeam team = findTeam(teamId);
        if (team == null) {
            throw logged(new InvalidInputException("No team found with ID " + teamId));
        }
        team.setStatus(TeamStatus.parse(newStatusText));
        fileManager.saveTeams(teams);
        AppLogger.info("Team " + team.getTeamId() + " availability changed to " + team.getStatus());
    }

    //Generate Rescue Report

    public synchronized String generateRescueReport() throws DataFileException {
        List<RescueIncident> completed = new ArrayList<>();
        List<RescueIncident> notCompleted = new ArrayList<>();
        for (RescueIncident i : getIncidentsByPriority()) {
            if (i.getStatus() == IncidentStatus.COMPLETED) {
                completed.add(i);
            } else {
                notCompleted.add(i);
            }
        }
        String path = fileManager.writeReport(completed, notCompleted, teams);
        AppLogger.info("Rescue report generated: " + path);
        return path;
    }

    //helpers

    private void addTeam(RescueTeam team) throws DuplicateDataException {
        if (findTeam(team.getTeamId()) != null) {
            throw new DuplicateDataException("Duplicate team ID " + team.getTeamId());
        }
        teams.add(team);
    }

    private void addIncident(RescueIncident incident) throws DuplicateDataException {
        if (findIncident(incident.getIncidentId()) != null) {
            throw new DuplicateDataException("Duplicate incident ID " + incident.getIncidentId());
        }
        incidents.add(incident);
        updateNextIncidentNumber(incident.getIncidentId());
    }


    private void updateNextIncidentNumber(String incidentId) {
        try {
            int number = Integer.parseInt(incidentId.replace("INC-", ""));
            nextIncidentNumber.accumulateAndGet(number + 1, Math::max);
        } catch (NumberFormatException e) {

        }
    }


    private String generateIncidentId() {
        return String.format("INC-%04d", nextIncidentNumber.getAndIncrement());
    }


    private <T extends RescueException> T logged(T exception) {
        AppLogger.warning(exception.getClass().getSimpleName() + ": " + exception.getMessage());
        return exception;
    }

    public synchronized RescueTeam findTeam(String teamId) {
        if (teamId == null) {
            return null;
        }
        for (RescueTeam t : teams) {
            if (t.getTeamId().equalsIgnoreCase(teamId.trim())) {
                return t;
            }
        }
        return null;
    }

    private RescueIncident findIncident(String incidentId) {
        if (incidentId == null) {
            return null;
        }
        for (RescueIncident i : incidents) {
            if (i.getIncidentId().equalsIgnoreCase(incidentId.trim())) {
                return i;
            }
        }
        return null;
    }

    public synchronized void saveAll() throws DataFileException {
        fileManager.saveIncidents(incidents);
        fileManager.saveTeams(teams);
    }
    public String getDataFolder() {
        return fileManager.getDataDir();
    }
    FileManager getFileManager() {
        return fileManager;
    }

    TeamMatcher getTeamMatcher() {
        return teamMatcher;
    }
}