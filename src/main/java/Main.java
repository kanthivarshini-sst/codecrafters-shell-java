package main.java;

import java.util.Scanner;

public class Main {
    public static void main(String[] args) {
        // Create a single scanner instance outside the loop to read from standard input
        Scanner scanner = new Scanner(System.in);

        while (true) {
            // Print the shell prompt (using print ensures the cursor stays on the same line)
            System.out.print("$ ");
            
            // Check if there is another line of input; if the stream ends (EOF), exit the loop
            if (!scanner.hasNextLine()) {
                break; 
            }
            
            // Read the user's command
            String input = scanner.nextLine();
            
            // In the next stages, you will add parsing logic here to handle commands like 'exit'
        }
    }
}