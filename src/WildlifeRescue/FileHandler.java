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
}

