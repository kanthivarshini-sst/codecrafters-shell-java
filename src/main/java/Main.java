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

            // For now, print "command not found" for any command
            System.out.println(input + ": command not found");
        }
    }
}