import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;

public class ConsoleSmokeTest {
    private static String run(Path data, String input) throws Exception {
        String java = Path.of(System.getProperty("java.home"), "bin", "java").toString();
        Process process = new ProcessBuilder(java, "-cp", System.getProperty("java.class.path"),
                "CollegeManagementSystem", data.toString()).redirectErrorStream(true).start();
        try (OutputStream out = process.getOutputStream()) {
            out.write(input.getBytes(StandardCharsets.UTF_8));
        }
        String output = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        if (process.waitFor() != 0 || output.contains("Unable to run:") || output.contains("Error:"))
            throw new AssertionError(output);
        return output;
    }
    private static void contains(String output, String expected) {
        if (!output.contains(expected)) throw new AssertionError("Missing: " + expected + "\n" + output);
    }
    public static void main(String[] args) throws Exception {
        Path data = Files.createTempDirectory("college-smoke-");
        String input = String.join("\n", "1", "admin", "admin123",
            "1", "1", "S200", "Test", "Student", "CSE", "2", "9876543210", "pass", "6",
            "2", "1", "S200", "1", "1000", "2", "S200", "1", "250", "7",
            "3", "1", "S200", "1", "Math", "39", "6",
            "4", "1", "E200", "Test Staff", "CSE", "Lecturer", "50000", "staffpass",
            "4", "E200", "2026-01", "3", "9", "5", "6", "4", "");
        String first = run(data, input);
        contains(first, "Student added.");
        contains(first, "Payment recorded.");
        contains(first, "Marks added.");
        contains(first, "Salary processed.");
        contains(first, "Changes saved");
        String second = run(data, String.join("\n", "2", "S200", "pass", "2", "4", "7",
            "3", "E200", "staffpass", "2", "4", "4", ""));
        contains(second, "Math | 39 | Backlog");
        contains(second, "BUS 750.00");
        contains(second, "Net salary: 52500.00");
        System.out.println("Console smoke test passed.");
    }
}
