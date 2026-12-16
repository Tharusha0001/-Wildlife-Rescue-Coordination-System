package wildliferescue;

import wildliferescue.exception.DuplicateDataException;
import wildliferescue.exception.InvalidInputException;
import wildliferescue.exception.RescueException;
import wildliferescue.exception.TeamAssignmentException;
import wildliferescue.model.Animal;
import wildliferescue.model.AnimalType;
import wildliferescue.model.Condition;
import wildliferescue.model.IncidentStatus;
import wildliferescue.model.PriorityLevel;
import wildliferescue.model.RescueIncident;
import wildliferescue.model.RescueTeam;
import wildliferescue.model.TeamStatus;
import wildliferescue.service.IncidentManager;
import wildliferescue.service.PriorityCalculator;
import wildliferescue.service.TeamMatcher;
import wildliferescue.util.FileManager;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * All 27 unit and integration tests for the Urban Wildlife Rescue Coordination System.
 * Tests that save data use a temporary folder, so the real "data" folder is never changed.
 */
class WildlifeRescueTest {
    private final PriorityCalculator calculator = new PriorityCalculator();
    private final TeamMatcher matcher = new TeamMatcher();
    private Path tempDir;
    private IncidentManager manager;

    @BeforeEach
    void setUp() throws IOException {
        tempDir = Files.createTempDirectory("rescue-test");
        manager = new IncidentManager(new FileManager(tempDir.toString()));
    }

    @AfterEach
    void tearDown() {
        File[] files = tempDir.toFile().listFiles();
        if (files != null) {
            for (File f : files) {
                f.delete();
            }
        }
        tempDir.toFile().delete();
    }

    // PriorityCalculator (brief section 3)

    private RescueIncident incident(String type, int count, Condition condition, String location,
                                    boolean danger) throws RescueException {
        return new RescueIncident("INC-0001", Animal.create(type, count), condition, location,
                danger, List.of(), "Tester 0771234567");
    }

    @Test
    void injuredMammalInDangerOnRoadIsCritical() throws RescueException {
        RescueIncident incident = incident("MAMMAL", 1, Condition.INJURED, "Main road", true);
        calculator.assess(incident);
        // 40 injured + 30 danger + 3 (1 animal) + 10 road + 10 mammal = 93
        assertEquals(93, incident.getPriorityScore());
        assertEquals(PriorityLevel.CRITICAL, incident.getPriority());
    }

    @Test
    void displacedBirdInParkIsLow() throws RescueException {
        RescueIncident incident = incident("BIRD", 1, Condition.DISPLACED, "City park", false);
        calculator.assess(incident);
        // 10 displaced + 3 (1 animal) + 5 bird = 18
        assertEquals(18, incident.getPriorityScore());
        assertEquals(PriorityLevel.LOW, incident.getPriority());
    }

    @Test
    void classifyUsesCorrectBoundaries() {
        assertEquals(PriorityLevel.CRITICAL, calculator.classify(75));
        assertEquals(PriorityLevel.HIGH, calculator.classify(74));
        assertEquals(PriorityLevel.HIGH, calculator.classify(55));
        assertEquals(PriorityLevel.MEDIUM, calculator.classify(54));
        assertEquals(PriorityLevel.MEDIUM, calculator.classify(35));
        assertEquals(PriorityLevel.LOW, calculator.classify(34));
    }

    @Test
    void reptileScoresHigherThanBirdBecauseOfHandlingRisk() throws RescueException {
        RescueIncident reptile = incident("REPTILE", 1, Condition.TRAPPED, "Garden", false);
        RescueIncident bird = incident("BIRD", 1, Condition.TRAPPED, "Garden", false);
        assertTrue(calculator.calculateScore(reptile) > calculator.calculateScore(bird));
    }

    @Test
    void onlyFiveAnimalsAreCounted() throws RescueException {
        RescueIncident five = incident("BIRD", 5, Condition.TRAPPED, "Garden", false);
        RescueIncident twenty = incident("BIRD", 20, Condition.TRAPPED, "Garden", false);
        assertEquals(calculator.calculateScore(five), calculator.calculateScore(twenty));
    }

    // ================================================================ RescueTeam (brief sections 2 and 4)

    private RescueTeam team(TeamStatus status, int max, int load) throws InvalidInputException {
        return new RescueTeam("T01", List.of("Nimal"), List.of(AnimalType.BIRD),
                List.of("first aid"), List.of("Animal Carrier", "net"), status, max, load);
    }

    @Test
    void assignIncreasesLoadAndMarksTeamAssignedWhenFull() throws RescueException {
        RescueTeam team = team(TeamStatus.AVAILABLE, 2, 1);
        team.assign();
        assertEquals(2, team.getCurrentLoad());
        assertEquals(TeamStatus.ASSIGNED, team.getStatus());
        assertFalse(team.isAvailable());
    }

    @Test
    void assigningUnavailableTeamThrowsException() throws InvalidInputException {
        RescueTeam team = team(TeamStatus.UNAVAILABLE, 2, 0);
        assertThrows(TeamAssignmentException.class, team::assign);
    }

    @Test
    void releaseMakesFullTeamAvailableAgain() throws RescueException {
        RescueTeam team = team(TeamStatus.AVAILABLE, 1, 0);
        team.assign();
        team.release();
        assertEquals(0, team.getCurrentLoad());
        assertTrue(team.isAvailable());
    }

    @Test
    void cannotSetFullTeamToAvailable() throws RescueException {
        RescueTeam team = team(TeamStatus.AVAILABLE, 1, 0);
        team.assign();
        assertThrows(InvalidInputException.class, () -> team.setStatus(TeamStatus.AVAILABLE));
    }

    @Test
    void missingRequirementsListsOnlyWhatTheTeamLacks() throws InvalidInputException {
        RescueTeam team = team(TeamStatus.AVAILABLE, 2, 0);
        List<String> missing = team.missingRequirements(List.of("animal carrier", "First Aid", "ladder"));
        assertEquals(List.of("ladder"), missing);
    }

    @Test
    void invalidTeamInformationIsRejected() {
        assertThrows(InvalidInputException.class, () -> new RescueTeam("T02", List.of(),
                List.of(AnimalType.BIRD), List.of(), List.of(), TeamStatus.AVAILABLE, 2, 0));
        assertThrows(InvalidInputException.class, () -> new RescueTeam("T02", List.of("Kasun"),
                List.of(AnimalType.BIRD), List.of(), List.of(), TeamStatus.AVAILABLE, 2, 3));
    }

    //TeamMatcher (brief section 4)

    private RescueTeam matcherTeam(String id, AnimalType type, List<String> equipment, TeamStatus status, int load)
            throws InvalidInputException {
        return new RescueTeam(id, List.of("Member"), List.of(type), List.of(), equipment, status, 3, load);
    }

    @Test
    void returnsOnlySuitableTeamsLeastBusyFirst() throws RescueException {
        RescueIncident incident = new RescueIncident("INC-0001", Animal.create("BIRD", 1), Condition.TRAPPED,
                "Rooftop", true, List.of("ladder"), "Tester 0771234567");
        List<RescueTeam> teams = List.of(
                matcherTeam("BUSY", AnimalType.BIRD, List.of("ladder"), TeamStatus.AVAILABLE, 2),
                matcherTeam("FREE", AnimalType.BIRD, List.of("ladder"), TeamStatus.AVAILABLE, 0),
                matcherTeam("NOLADDER", AnimalType.BIRD, List.of("net"), TeamStatus.AVAILABLE, 0),
                matcherTeam("WRONGTYPE", AnimalType.REPTILE, List.of("ladder"), TeamStatus.AVAILABLE, 0),
                matcherTeam("OFF", AnimalType.BIRD, List.of("ladder"), TeamStatus.UNAVAILABLE, 0));

        List<RescueTeam> result = matcher.findSuitable(incident, teams);

        assertEquals(2, result.size());
        assertEquals("FREE", result.get(0).getTeamId());
        assertEquals("BUSY", result.get(1).getTeamId());
    }

    @Test
    void noSuitableTeamGivesEmptyList() throws RescueException {
        RescueIncident incident = new RescueIncident("INC-0002", Animal.create("MAMMAL", 1), Condition.INJURED,
                "River", true, List.of("boat"), "Tester 0771234567");
        List<RescueTeam> teams = List.of(matcherTeam("T01", AnimalType.BIRD, List.of("boat"), TeamStatus.AVAILABLE, 0));
        assertTrue(matcher.findSuitable(incident, teams).isEmpty());
    }

    //IncidentManager (use cases, exceptions, files, concurrency)

    private RescueIncident reportBirdNeedingLadder() throws RescueException {
        return manager.reportIncident("BIRD", 1, "TRAPPED", "Rooftop", true, List.of("ladder"), "Tester 0771234567");
    }

    @Test
    void reportIncidentGeneratesIdAssessesPriorityAndSaves() throws RescueException {
        RescueIncident incident = reportBirdNeedingLadder();
        assertEquals("INC-0001", incident.getIncidentId());
        assertEquals(IncidentStatus.REPORTED, incident.getStatus());
        assertTrue(incident.getPriorityScore() > 0);
        assertTrue(new File(tempDir.toFile(), "incidents.csv").exists());
    }

    @Test
    void invalidAnimalTypeAndMissingLocationAreRejected() {
        assertThrows(InvalidInputException.class, () ->
                manager.reportIncident("FISH", 1, "INJURED", "Lake", false, List.of(), "Tester 0771234567"));
        assertThrows(InvalidInputException.class, () ->
                manager.reportIncident("BIRD", 1, "INJURED", "  ", false, List.of(), "Tester 0771234567"));
    }

    @Test
    void assignWithoutRequiredEquipmentIsRejected() throws RescueException {
        RescueIncident incident = reportBirdNeedingLadder();
        manager.registerRescueTeam("T01", List.of("Nimal"), List.of("BIRD"), List.of(), List.of("net"), 2);
        assertThrows(TeamAssignmentException.class,
                () -> manager.assignRescueTeam(incident.getIncidentId(), "T01"));
    }

    @Test
    void assignUnavailableTeamIsRejected() throws RescueException {
        RescueIncident incident = reportBirdNeedingLadder();
        manager.registerRescueTeam("T01", List.of("Nimal"), List.of("BIRD"), List.of(), List.of("ladder"), 2);
        manager.updateTeamAvailability("T01", "UNAVAILABLE");
        assertThrows(TeamAssignmentException.class,
                () -> manager.assignRescueTeam(incident.getIncidentId(), "T01"));
    }

    @Test
    void fullAssignmentAndCompletionFlow() throws RescueException {
        RescueIncident incident = reportBirdNeedingLadder();
        manager.registerRescueTeam("T01", List.of("Nimal"), List.of("BIRD"), List.of(), List.of("ladder"), 1);

        assertEquals(1, manager.searchAvailableTeams(incident.getIncidentId()).size());
        manager.assignRescueTeam(incident.getIncidentId(), "T01");
        assertEquals(IncidentStatus.ASSIGNED, incident.getStatus());
        assertEquals(TeamStatus.ASSIGNED, manager.findTeam("T01").getStatus());

        manager.updateIncidentStatus(incident.getIncidentId(), "IN_PROGRESS", "T01");
        manager.updateIncidentStatus(incident.getIncidentId(), "COMPLETED", "T01");
        assertEquals(IncidentStatus.COMPLETED, incident.getStatus());
        assertEquals(0, manager.findTeam("T01").getCurrentLoad());
    }

    @Test
    void noSuitableTeamLeadsToPendingAssignment() throws RescueException {
        RescueIncident incident = reportBirdNeedingLadder();
        assertTrue(manager.searchAvailableTeams(incident.getIncidentId()).isEmpty());
        manager.setPendingAssignment(incident.getIncidentId());
        assertEquals(IncidentStatus.PENDING_ASSIGNMENT, incident.getStatus());
    }

    @Test
    void invalidStatusChangeIsRejected() throws RescueException {
        RescueIncident incident = reportBirdNeedingLadder();
        assertThrows(InvalidInputException.class,
                () -> manager.updateIncidentStatus(incident.getIncidentId(), "COMPLETED", null));
    }

    @Test
    void duplicateTeamIdIsRejected() throws RescueException {
        manager.registerRescueTeam("T01", List.of("Nimal"), List.of("BIRD"), List.of(), List.of(), 2);
        assertThrows(DuplicateDataException.class, () ->
                manager.registerRescueTeam("t01", List.of("Kasun"), List.of("BIRD"), List.of(), List.of(), 2));
    }

    @Test
    void savedDataIsLoadedAgain() throws RescueException {
        reportBirdNeedingLadder();
        manager.registerRescueTeam("T01", List.of("Nimal"), List.of("BIRD"), List.of(), List.of("ladder"), 2);

        IncidentManager reloaded = new IncidentManager(new FileManager(tempDir.toString()));
        reloaded.loadData();
        assertEquals(1, reloaded.getAllIncidents().size());
        assertEquals(1, reloaded.getAllTeams().size());
        RescueIncident next = reloaded.reportIncident("MAMMAL", 1, "INJURED", "Road", true, List.of(), "Tester 0771234567");
        assertEquals("INC-0002", next.getIncidentId());
    }

    @Test
    void concurrentReportsGetUniqueIds() throws Exception {
        int reports = 20;
        List<String> ids = Collections.synchronizedList(new ArrayList<>());
        ExecutorService pool = Executors.newFixedThreadPool(4);
        for (int i = 0; i < reports; i++) {
            pool.submit(() -> {
                ids.add(manager.reportIncident("BIRD", 1, "INJURED", "Park", false, List.of(), "Tester 0771234567")
                        .getIncidentId());
                return null;
            });
        }
        pool.shutdown();
        assertTrue(pool.awaitTermination(10, TimeUnit.SECONDS));

        Set<String> unique = new HashSet<>(ids);
        assertEquals(reports, unique.size());
        assertEquals(reports, manager.getAllIncidents().size());
    }
    @Test
    void locationWithoutWordsAndContactWithoutPhoneAreRejected() {
        assertThrows(InvalidInputException.class, () ->
                manager.reportIncident("BIRD", 1, "INJURED", "4", false, List.of(), "Tester 0771234567"));
        assertThrows(InvalidInputException.class, () ->
                manager.reportIncident("BIRD", 1, "INJURED", "City park", false, List.of(), "545"));
        assertEquals(0, manager.getAllIncidents().size());
    }

    @Test
    void invalidDangerValueInCsvIsSkipped() throws Exception {
        Files.writeString(tempDir.resolve("incidents.csv"),
                "incidentId,animalType,count,condition,location,danger,requirements,reporter,score,priority,status,teamId\n"
                        + "INC-0001,BIRD,1,INJURED,Park,false,,Tester 0771234567,48,MEDIUM,REPORTED,\n"
                        + "INC-0002,BIRD,1,INJURED,Park,yes,,Tester 0771234567,48,MEDIUM,REPORTED,\n");
        manager.loadData();
        assertEquals(1, manager.getAllIncidents().size());
    }

    @Test
    void fullTeamLoadedAsAvailableBecomesAssigned() throws InvalidInputException {
        RescueTeam team = team(TeamStatus.AVAILABLE, 2, 2);
        assertEquals(TeamStatus.ASSIGNED, team.getStatus());
        assertFalse(team.isAvailable());
    }

    @Test
    void invalidCsvLinesAreSkipped() throws Exception {
        Files.writeString(tempDir.resolve("teams.csv"),
                "teamId,members,categories,skills,equipment,status,maxIncidents,currentLoad\n"
                        + "T01,Nimal,BIRD,,net,AVAILABLE,2,0\n"
                        + "T02,Kasun,DOG,,net,AVAILABLE,2,0\n"            // invalid animal type
                        + "T03,Amal,BIRD,,net,AVAILABLE,two,0\n"          // invalid number
                        + "T01,Ruwan,BIRD,,net,AVAILABLE,2,0\n");         // duplicate ID
        manager.loadData();
        assertEquals(1, manager.getAllTeams().size());
    }
}