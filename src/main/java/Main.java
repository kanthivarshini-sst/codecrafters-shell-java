import java.util.Scanner;
import java.nio.file.Files;
import java.nio.file.Paths;

public class Main {
    public static void main(String[] args) throws Exception {
        Scanner scanner = new Scanner(System.in);

        while (true) {
            // Print the shell prompt
            System.out.print("$ ");
            System.out.flush();

            // Read the command
            String input = scanner.nextLine().trim();

            // Handle empty input
            if (input.isEmpty()) {
                continue;
            }

            // Handle exit builtin command
            if (input.equals("exit")) {
                break;
            }

            // Handle echo builtin command
            if (input.startsWith("echo ")) {
                System.out.println(input.substring(5));
                continue;
            }

            // Handle type builtin command
            if (input.startsWith("type ")) {
                String command = input.substring(5).trim();
                handleTypeCommand(command);
                continue;
            }

            // For now, print "command not found" for any command
            System.out.println(input + ": command not found");
        }
    }

    private static void handleTypeCommand(String command) {
        // Check if it's a builtin
        if (command.equals("echo") || command.equals("exit") || command.equals("type")) {
            System.out.println(command + " is a shell builtin");
            return;
        }

        // Search for executable in PATH
        String path = System.getenv("PATH");
        if (path != null) {
            String[] directories = path.split(java.io.File.pathSeparator);
            for (String dir : directories) {
                String fullPath = dir + java.io.File.separator + command;
                try {
                    if (Files.exists(Paths.get(fullPath)) && Files.isExecutable(Paths.get(fullPath))) {
                        System.out.println(command + " is " + fullPath);
                        return;
                    }
                } catch (Exception e) {
                    // Ignore errors and continue to next directory
                }
            }
        }

        // Not found
        System.out.println(command + ": not found");
    }
}