package main.java;

import java.util.Scanner;

public class Main {
    public static void main(String[] args) {
        // CodeCrafters templates usually have a loop or a simple print statement.
        // For a shell, you want to continuously show the prompt and read input.
        while (true) {
            System.out.print("$ ");
            
            Scanner scanner = new Scanner(System.util.in);
            if (!scanner.hasNextLine()) {
                break; // Exit if input stream ends
            }
            
            String input = scanner.nextLine();
            // In later stages, you'll parse and execute commands here.
        }
    }
}