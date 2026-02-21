package Blantyre_Health_Facility_Surveillance;

import java.util.*;
import java.io.*;
import java.text.SimpleDateFormat;

public class Main {

    private static final String[] COMMON_DISEASES = {
        "Malaria", "Cholera", "Tuberculosis", "TB", "HIV", "HIV/AIDS",
        "Measles", "Typhoid Fever", "SARI", "Diarrhoea", "Dysentery",
        "Meningococcal Meningitis", "Meningitis", "Acute Flaccid Paralysis", "AFP",
        "Neonatal Tetanus", "Rabies", "Mpox", "Yellow Fever", "Pneumonia", "Schistosomiasis"
    };

    private static final SimpleDateFormat MONTH_SDF = new SimpleDateFormat("yyyy-MM");

    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);

        String month = MONTH_SDF.format(new Date());
        String logFile = "/sdcard/Download/blantyre_health_log_" + month + ".csv";

        HStream analyzer = new HStream(50);        
        analyzer.enableLogging(logFile);

     
        analyzer.loadRecentCases(logFile, 50);

        System.out.println("=============================================================");
        System.out.println("   BLANTYRE HEALTH FACILITY - DISEASE SURVEILLANCE TOOL     ");
        System.out.println("   Window: last 50 cases | Log: " + logFile);
        System.out.println("=============================================================");
        System.out.println("Commands: add <disease> | stats | history [num] | report | diseases | reset | exit");
        System.out.println("=============================================================");

        while (true) {
            System.out.print("> ");
            String line = sc.nextLine().trim();
            if (line.isEmpty()) continue;

            String command = line.toLowerCase();

            if (command.equals("exit")) {
                System.out.println("Goodbye! Stay safe.");
                break;
            }

            if (command.startsWith("add ")) {
                String disease = line.substring(4).trim();
                handleAdd(analyzer, disease);
            }
            else if (command.equals("stats")) {
                printStats(analyzer);
            }
            else if (command.startsWith("history")) {
                int num = 15;
                String[] parts = line.split("\\s+");
                if (parts.length > 1) {
                    try { num = Integer.parseInt(parts[1]); } catch (Exception ignored) {}
                }
                printHistory(logFile, num);
            }
            else if (command.equals("report")) {
                generateReport(analyzer, logFile);
            }
            else if (command.equals("diseases")) {
                printDiseaseList();
            }
            else if (command.equals("reset")) {
                analyzer.reset();
                System.out.println("→ System reset. Log file is still saved.");
            }
            else {
                System.out.println("→ Unknown command. Type 'diseases' for valid names.");
            }
        }

        sc.close();
    }

    private static void handleAdd(HStream analyzer, String disease) {
        if (disease.isEmpty()) {
            System.out.println("→ Please type a disease after 'add'");
            return;
        }

        boolean known = false;
        for (String d : COMMON_DISEASES) {
            if (d.equalsIgnoreCase(disease)) {
                known = true;
                disease = d;   
                break;
            }
        }

        if (!known) {
            System.out.println("→ Warning: '" + disease + "' not in standard MoH list.");
        }

        analyzer.add(disease);
        System.out.println("→ Added: " + disease);
    }

    private static void printStats(HStream analyzer) {
        System.out.println("┌─────────────────────────────────────────────────────┐");
        System.out.printf("│ Total cases in window     : %-23d │%n", analyzer.getCurrentWindowCount());
        System.out.printf("│ First non-repeating       : %-23s │%n", analyzer.getFirstNonRepeating());
        System.out.printf("│ Most frequent             : %-23s │%n", analyzer.getMostFrequent());
        System.out.printf("│ Unique (freq=1) diseases  : %-23d │%n", analyzer.getUniqueCount());
        System.out.println("└─────────────────────────────────────────────────────┘");
    }

    private static void printHistory(String logFile, int num) {
        List<String> lines = new ArrayList<String>();
        try {
            BufferedReader br = new BufferedReader(new FileReader(logFile));
            String line;
            boolean first = true;
            while ((line = br.readLine()) != null) {
                if (first) { first = false; continue; }
                if (!line.trim().isEmpty()) lines.add(line);
            }
            br.close();
        } catch (Exception e) {
            System.out.println("No history yet.");
            return;
        }

        int start = Math.max(0, lines.size() - num);
        System.out.println("Last " + Math.min(num, lines.size()) + " cases:");
        for (int i = start; i < lines.size(); i++) {
            System.out.println(lines.get(i));
        }
    }

    private static void generateReport(HStream analyzer, String logFile) {
        String reportFile = "/sdcard/Download/blantyre_daily_report_" + new SimpleDateFormat("yyyy-MM-dd").format(new Date()) + ".csv";

        Map<String, Integer> freqMap = analyzer.getFrequencyMap();
        List<Map.Entry<String, Integer>> sorted = new ArrayList<Map.Entry<String, Integer>>(freqMap.entrySet());
        Collections.sort(sorted, new Comparator<Map.Entry<String, Integer>>() {
            public int compare(Map.Entry<String, Integer> a, Map.Entry<String, Integer> b) {
                return b.getValue().compareTo(a.getValue());
            }
        });

        System.out.println("\n=== DAILY REPORT ===");
        System.out.println("Total cases today in window: " + analyzer.getCurrentWindowCount());
        System.out.println("Top diseases:");
        try {
            PrintWriter pw = new PrintWriter(new FileWriter(reportFile));
            pw.println("Disease,Count,Percentage");
            int total = analyzer.getCurrentWindowCount();

            for (Map.Entry<String, Integer> e : sorted) {
                double perc = total == 0 ? 0 : (e.getValue() * 100.0 / total);
                System.out.printf("  %-20s : %3d  (%.1f%%)%n", e.getKey(), e.getValue(), perc);
                pw.printf("%s,%d,%.1f%n", e.getKey(), e.getValue(), perc);
            }
            pw.close();
            System.out.println("\n→ Report saved as: " + reportFile);
            System.out.println("   Open in Excel and submit to DHIS2 / District Office");
        } catch (Exception e) {
            System.out.println("Could not save report file.");
        }
    }

    private static void printDiseaseList() {
        System.out.println("Standard MoH / Blantyre diseases (use any of these):");
        for (String d : COMMON_DISEASES) {
            System.out.println("  • " + d);
        }
    }
}