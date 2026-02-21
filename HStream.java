package Blantyre_Health_Facility_Surveillance;


import java.util.*;
import java.io.*;
import java.text.SimpleDateFormat;

public class HStream {

    private final Map<String, Integer> freq;
    private final Map<String, Node> nodeMap;
    private final Node head, tail;
    private final LinkedList<String> window;
    private final int windowSize;

    private String mostFrequent;
    private int maxFreq;
    private int freqOneCount;

    // Logging
    private boolean loggingEnabled = false;
    private String logFilePath;
    private static final SimpleDateFormat LOG_SDF = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");

    public HStream(int windowSize) {
        this.windowSize = windowSize;

        freq = new HashMap<String, Integer>();
        nodeMap = new HashMap<String, Node>();
        window = new LinkedList<String>();

        head = new Node(null);
        tail = new Node(null);
        head.next = tail;
        tail.prev = head;

        mostFrequent = null;
        maxFreq = 0;
        freqOneCount = 0;
    }

    public void enableLogging(String filePath) {
        this.logFilePath = filePath;
        this.loggingEnabled = true;
    }

    public void add(String disease) {
        add(disease, true);
    }

    private void add(String disease, boolean doLog) {
        if (disease == null || (disease = disease.trim()).isEmpty()) return;

        window.add(disease);
        Integer current = freq.get(disease);
        if (current == null) current = 0;
        freq.put(disease, current + 1);
        int newCount = current + 1;

        removeFromFreqOneList(disease);

        if (newCount == 1) {
            addToFreqOneList(disease);
        }

        if (window.size() > windowSize) {
            String old = window.poll();
            Integer oldCountObj = freq.get(old);
            int oldCount = (oldCountObj == null) ? 0 : oldCountObj;
            int newOldCount = oldCount - 1;

            if (newOldCount <= 0) {
                freq.remove(old);
            } else {
                freq.put(old, newOldCount);
            }

            removeFromFreqOneList(old);

            if (newOldCount == 1) {
                addToFreqOneList(old);
            }
        }

        if (doLog && loggingEnabled) {
            appendToLog(disease);
        }

        updateMostFrequent();
    }

    private void appendToLog(String disease) {
        try {
            File file = new File(logFilePath);
            boolean isNewFile = !file.exists();
            PrintWriter pw = new PrintWriter(new FileWriter(file, true));
            if (isNewFile) {
                pw.println("Timestamp,Disease");
            }
            String ts = LOG_SDF.format(new Date());
            pw.println(ts + "," + disease);
            pw.close();
        } catch (Exception e) {
            // silent - don't disturb workflow
        }
    }

    public void loadRecentCases(String filePath, int maxCases) {
        List<String> allDiseases = readDiseasesFromLog(filePath);
        if (allDiseases.isEmpty()) return;

        int start = Math.max(0, allDiseases.size() - maxCases);
        reset();

        for (int i = start; i < allDiseases.size(); i++) {
            add(allDiseases.get(i), false);   // no double-logging
        }
    }

    private List<String> readDiseasesFromLog(String filePath) {
        List<String> list = new ArrayList<String>();
        File file = new File(filePath);
        if (!file.exists()) return list;

        try {
            BufferedReader br = new BufferedReader(new FileReader(file));
            String line;
            boolean firstLine = true;
            while ((line = br.readLine()) != null) {
                if (firstLine) { firstLine = false; continue; }
                if (line.trim().isEmpty()) continue;
                String[] parts = line.split(",", 2);
                if (parts.length >= 2) {
                    list.add(parts[1].trim());
                }
            }
            br.close();
        } catch (Exception e) {
            System.out.println("Warning: Could not load previous log.");
        }
        return list;
    }

    // === existing helper methods (same as before) ===
    private void removeFromFreqOneList(String disease) {
        Node node = nodeMap.remove(disease);
        if (node != null) {
            node.prev.next = node.next;
            node.next.prev = node.prev;
            freqOneCount--;
        }
    }

    private void addToFreqOneList(String disease) {
        Node node = new Node(disease);
        node.prev = tail.prev;
        node.next = tail;
        tail.prev.next = node;
        tail.prev = node;
        nodeMap.put(disease, node);
        freqOneCount++;
    }

    private void updateMostFrequent() {
        if (freq.isEmpty()) {
            mostFrequent = null;
            maxFreq = 0;
            return;
        }
        mostFrequent = null;
        maxFreq = 0;
        for (Map.Entry<String, Integer> entry : freq.entrySet()) {
            int count = entry.getValue();
            if (count > maxFreq) {
                maxFreq = count;
                mostFrequent = entry.getKey();
            }
        }
    }

    public String getFirstNonRepeating() {
        return (head.next != tail) ? head.next.disease : "None";
    }

    public String getMostFrequent() {
        if (mostFrequent == null) return "None";
        return mostFrequent + " (" + maxFreq + ")";
    }

    public int getUniqueCount() {
        return freqOneCount;
    }

    public int getCurrentWindowCount() {
        return window.size();
    }

    public Map<String, Integer> getFrequencyMap() {
        return new HashMap<String, Integer>(freq);
    }

    public void reset() {
        freq.clear();
        nodeMap.clear();
        window.clear();
        head.next = tail;
        tail.prev = head;
        mostFrequent = null;
        maxFreq = 0;
        freqOneCount = 0;
    }

    private static class Node {
        String disease;
        Node prev, next;
        Node(String disease) { this.disease = disease; }
    }
}