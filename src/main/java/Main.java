import java.util.Scanner;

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
                if (command.equals("echo") || command.equals("exit") || command.equals("type")) {
                    System.out.println(command + " is a shell builtin");
                } else {
                    System.out.println(command + ": not found");
                }
                continue;
            }

            // For now, print "command not found" for any command
            System.out.println(input + ": command not found");
        }
    }
}