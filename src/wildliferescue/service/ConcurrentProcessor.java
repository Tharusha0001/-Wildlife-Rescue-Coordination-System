package wildliferescue.service;

import wildliferescue.exception.DataFileException;
import wildliferescue.exception.InvalidInputException;
import wildliferescue.exception.RescueException;
import wildliferescue.model.RescueIncident;
import wildliferescue.model.RescueTeam;
import wildliferescue.util.AppLogger;
import wildliferescue.util.FileManager;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

public class ConcurrentProcessor {
    private static final int THREAD_COUNT = 3;
    private final IncidentManager manager;

    public ConcurrentProcessor(IncidentManager manager) {
        this.manager = manager;
    }

    public List<String> processIncomingReports() throws DataFileException {
        List<String[]> rows = manager.getFileManager().loadIncomingReports();
        List<Callable<String>> tasks = new ArrayList<>();
        for (int i = 0; i < rows.size(); i++) {
            tasks.add(new ReportTask(rows.get(i), i + 2));     // +2: header is line 1
        }
        List<String> results = runAll(tasks);
        manager.getFileManager().clearIncomingReports();
        AppLogger.info("Processed " + rows.size() + " incoming reports using " + THREAD_COUNT + " threads");
        return results;
    }

    public List<String> assessAllPriorities() {
        List<Callable<String>> tasks = new ArrayList<>();
        for (RescueIncident incident : manager.getAllIncidents()) {
            tasks.add(new PriorityTask(incident));
        }
        List<String> results = runAll(tasks);
        AppLogger.info("Recalculated " + tasks.size() + " priorities using " + THREAD_COUNT + " threads");
        try {
            manager.saveAll();
        } catch (DataFileException e) {
            results.add("Could not save priorities: " + e.getMessage());
        }
        return results;
    }

    public Map<RescueIncident, List<RescueTeam>> searchTeamsForPendingIncidents() {
        List<RescueIncident> pending = manager.getUnassignedIncidents();
        List<RescueTeam> teams = manager.getAllTeams();
        Map<RescueIncident, List<RescueTeam>> result = new LinkedHashMap<>();

        ExecutorService pool = Executors.newFixedThreadPool(THREAD_COUNT);
        try {
            Map<RescueIncident, Future<List<RescueTeam>>> futures = new LinkedHashMap<>();
            for (RescueIncident incident : pending) {
                futures.put(incident, pool.submit(new TeamSearchTask(incident, teams)));
            }
            for (Map.Entry<RescueIncident, Future<List<RescueTeam>>> entry : futures.entrySet()) {
                try {
                    result.put(entry.getKey(), entry.getValue().get());
                } catch (InterruptedException | ExecutionException e) {
                    result.put(entry.getKey(), new ArrayList<>());
                }
            }
        } finally {
            pool.shutdown();
        }
        AppLogger.info("Searched teams for " + pending.size() + " unassigned incidents using "
                + THREAD_COUNT + " threads");
        return result;
    }

    private List<String> runAll(List<Callable<String>> tasks) {
        List<String> results = new ArrayList<>();
        ExecutorService pool = Executors.newFixedThreadPool(THREAD_COUNT);
        try {
            for (Future<String> future : pool.invokeAll(tasks)) {
                try {
                    results.add(future.get());
                } catch (ExecutionException e) {
                    results.add("Task failed: " + e.getCause().getMessage());
                }
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            results.add("Processing was interrupted.");
        } finally {
            pool.shutdown();
        }
        return results;
    }

    //  worker tasks

    private class ReportTask implements Callable<String> {
        private final String[] row;
        private final int lineNumber;

        ReportTask(String[] row, int lineNumber) {
            this.row = row;
            this.lineNumber = lineNumber;
        }

        @Override
        public String call() {
            String thread = Thread.currentThread().getName();
            try {
                if (row.length != 7) {
                    throw new DataFileException("Expected 7 columns but found " + row.length);
                }
                int count = Integer.parseInt(row[1].trim());
                RescueIncident incident = manager.reportIncident(row[0], count, row[2], row[3],
                        FileManager.parseBoolean(row[4]), FileManager.split(row[5]), row[6]);
                return "[" + thread + "] line " + lineNumber + " -> " + incident.getIncidentId()
                        + " reported (" + incident.getPriority() + ")";
            } catch (RescueException e) {
                return "[" + thread + "] line " + lineNumber + " rejected: " + e.getMessage();
            } catch (NumberFormatException e) {
                return "[" + thread + "] line " + lineNumber + " rejected: invalid number of animals";
            }
        }
    }

    private class PriorityTask implements Callable<String> {
        private final RescueIncident incident;

        PriorityTask(RescueIncident incident) {
            this.incident = incident;
        }

        @Override
        public String call() {
            String thread = Thread.currentThread().getName();
            try {
                manager.assessIncidentPriority(incident);
                return "[" + thread + "] " + incident.getIncidentId() + " -> score "
                        + incident.getPriorityScore() + " (" + incident.getPriority() + ")";
            } catch (InvalidInputException e) {
                return "[" + thread + "] " + incident.getIncidentId() + " failed: " + e.getMessage();
            }
        }
    }

    private class TeamSearchTask implements Callable<List<RescueTeam>> {
        private final RescueIncident incident;
        private final List<RescueTeam> teams;

        TeamSearchTask(RescueIncident incident, List<RescueTeam> teams) {
            this.incident = incident;
            this.teams = teams;
        }

        @Override
        public List<RescueTeam> call() {
            System.out.println("[" + Thread.currentThread().getName() + "] searching teams for "
                    + incident.getIncidentId());
            return manager.getTeamMatcher().findSuitable(incident, teams);
        }
    }
}