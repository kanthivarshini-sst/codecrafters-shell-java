import java.util.Scanner;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.io.PrintStream;

public class Main {
    private static String currentDirectory = System.getProperty("user.dir");

    // Class to hold redirection information
    static class RedirectionInfo {
        String filename;
        boolean hasRedirection;
        
        RedirectionInfo(String filename, boolean hasRedirection) {
            this.filename = filename;
            this.hasRedirection = hasRedirection;
        }
    }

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

            // Parse the input into command and arguments, handling quotes
            List<String> parsedArgs = parseArguments(input);
            if (parsedArgs.isEmpty()) {
                continue;
            }

            // Check for output redirection
            RedirectionInfo redirectInfo = extractRedirection(parsedArgs);

            String command = parsedArgs.get(0);
            String[] commandArgs = parsedArgs.size() > 1 ? 
                parsedArgs.subList(1, parsedArgs.size()).toArray(new String[0]) : 
                new String[0];

            // Set up output stream for redirection if needed
            PrintStream originalOut = System.out;
            PrintStream redirectOut = null;
            
            try {
                if (redirectInfo.hasRedirection) {
                    redirectOut = new PrintStream(new java.io.FileOutputStream(redirectInfo.filename));
                    System.setOut(redirectOut);
                }

                // Handle exit builtin command
                if (command.equals("exit")) {
                    break;
                }

                // Handle echo builtin command
                if (command.equals("echo")) {
                    if (commandArgs.length > 0) {
                        System.out.println(String.join(" ", commandArgs));
                    } else {
                        System.out.println();
                    }
                    continue;
                }

                // Handle pwd builtin command
                if (command.equals("pwd")) {
                    System.out.println(currentDirectory);
                    continue;
                }

                // Handle cd builtin command
                if (command.equals("cd")) {
                    if (commandArgs.length > 0) {
                        handleCdCommand(commandArgs[0]);
                    }
                    continue;
                }

                // Handle type builtin command
                if (command.equals("type")) {
                    if (commandArgs.length > 0) {
                        handleTypeCommand(commandArgs[0]);
                    }
                    continue;
                }

                // Try to execute as external program
                if (!executeExternalProgram(command, commandArgs, redirectInfo)) {
                    System.out.println(command + ": command not found");
                }
            } finally {
                // Restore original output stream
                if (redirectOut != null) {
                    System.setOut(originalOut);
                    redirectOut.close();
                }
            }
        }
    }

    private static List<String> parseArguments(String input) {
        List<String> args = new ArrayList<>();
        StringBuilder currentArg = new StringBuilder();
        boolean inSingleQuote = false;
        boolean inDoubleQuote = false;
        
        for (int i = 0; i < input.length(); i++) {
            char c = input.charAt(i);
            
            // Handle backslash escaping outside quotes
            if (c == '\\' && !inSingleQuote && !inDoubleQuote) {
                // Look ahead to the next character
                if (i + 1 < input.length()) {
                    // Skip the backslash and include the next character literally
                    currentArg.append(input.charAt(i + 1));
                    i++; // Skip the next character since we've already processed it
                } else {
                    // Backslash at end of input, treat as literal
                    currentArg.append(c);
                }
            } else if (c == '\\' && inDoubleQuote) {
                // Backslash inside double quotes - only escapes ", \, $, `, and newline
                if (i + 1 < input.length()) {
                    char nextChar = input.charAt(i + 1);
                    if (nextChar == '"' || nextChar == '\\' || nextChar == '$' || nextChar == '`') {
                        // These characters are escaped - consume the backslash and include the next char literally
                        currentArg.append(nextChar);
                        i++; // Skip the next character
                    } else {
                        // For other characters, the backslash is literal
                        currentArg.append(c);
                    }
                } else {
                    // Backslash at end of input inside double quotes, treat as literal
                    currentArg.append(c);
                }
            } else if (c == '\'' && !inDoubleQuote) {
                // Single quote toggle (only outside double quotes)
                inSingleQuote = !inSingleQuote;
            } else if (c == '"' && !inSingleQuote) {
                // Double quote toggle (only outside single quotes)
                inDoubleQuote = !inDoubleQuote;
            } else if (Character.isWhitespace(c) && !inSingleQuote && !inDoubleQuote) {
                // Whitespace outside quotes - argument separator
                if (currentArg.length() > 0) {
                    args.add(currentArg.toString());
                    currentArg = new StringBuilder();
                }
            } else {
                // Regular character (preserve all characters including spaces within quotes)
                currentArg.append(c);
            }
        }
        
        // Add the last argument if any
        if (currentArg.length() > 0) {
            args.add(currentArg.toString());
        }
        
        return args;
    }

    private static RedirectionInfo extractRedirection(List<String> args) {
        // Look for > or 1> operators in the arguments
        for (int i = 0; i < args.size(); i++) {
            String arg = args.get(i);
            if (arg.equals(">") || arg.equals("1>")) {
                // Next argument should be the filename
                if (i + 1 < args.size()) {
                    String filename = args.get(i + 1);
                    // Remove the operator and filename from the list
                    args.remove(i + 1);  // Remove filename
                    args.remove(i);      // Remove operator
                    return new RedirectionInfo(filename, true);
                }
                break;
            }
        }
        return new RedirectionInfo(null, false);
    }

    private static void handleCdCommand(String path) {
        try {
            // Handle tilde expansion for home directory
            String expandedPath = path;
            if (path.startsWith("~")) {
                String homeDir = System.getenv("HOME");
                if (homeDir == null) {
                    // Fallback for Windows or systems without HOME
                    homeDir = System.getProperty("user.home");
                }
                if (path.equals("~")) {
                    expandedPath = homeDir;
                } else if (path.startsWith("~/")) {
                    expandedPath = homeDir + path.substring(1);
                }
            }

            // Resolve the path relative to current directory if it's a relative path
            java.io.File targetDir;
            if (new java.io.File(expandedPath).isAbsolute()) {
                targetDir = new java.io.File(expandedPath);
            } else {
                targetDir = new java.io.File(currentDirectory, expandedPath);
            }

            // Get the canonical (absolute) path
            String resolvedPath = targetDir.getCanonicalPath();

            // Check if the resolved path exists and is a directory
            if (Files.exists(Paths.get(resolvedPath)) && Files.isDirectory(Paths.get(resolvedPath))) {
                // Change to the directory
                currentDirectory = resolvedPath;
            } else {
                System.out.println("cd: " + path + ": No such file or directory");
            }
        } catch (Exception e) {
            System.out.println("cd: " + path + ": No such file or directory");
        }
    }

    private static void handleTypeCommand(String command) {
        // Check if it's a builtin
        if (command.equals("echo") || command.equals("exit") || command.equals("type") || command.equals("pwd") || command.equals("cd")) {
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

    private static boolean executeExternalProgram(String command, String[] args, RedirectionInfo redirectInfo) {
        // Search for executable in PATH
        String path = System.getenv("PATH");
        if (path != null) {
            String[] directories = path.split(java.io.File.pathSeparator);
            for (String dir : directories) {
                String fullPath = dir + java.io.File.separator + command;
                try {
                    if (Files.exists(Paths.get(fullPath)) && Files.isExecutable(Paths.get(fullPath))) {
                        // Build the command string with properly quoted command name and arguments
                        StringBuilder cmdBuilder = new StringBuilder();
                        
                        // Quote the command name if it contains spaces or special characters
                        if (command.contains(" ") || command.contains("'") || command.contains("\"")) {
                            cmdBuilder.append("\"").append(command.replace("\\", "\\\\").replace("\"", "\\\"").replace("$", "\\$").replace("`", "\\`")).append("\"");
                        } else {
                            cmdBuilder.append(command);
                        }
                        
                        // Add the arguments, properly quoted
                        for (String arg : args) {
                            cmdBuilder.append(" \"").append(arg.replace("\\", "\\\\").replace("\"", "\\\"").replace("$", "\\$").replace("`", "\\`")).append("\"");
                        }

                        // Execute using bash with the full path in PATH
                        List<String> commandList = new ArrayList<>();
                        commandList.add("sh");
                        commandList.add("-c");
                        commandList.add(cmdBuilder.toString());

                        // Execute the program
                        ProcessBuilder pb = new ProcessBuilder(commandList);
                        pb.environment().put("PATH", path);
                        pb.directory(new java.io.File(currentDirectory));
                        
                        // Handle output redirection and stream inheritance
                        if (redirectInfo.hasRedirection) {
                            // Redirect stdout to file, but keep stderr and stdin inherited
                            pb.redirectOutput(ProcessBuilder.Redirect.to(new java.io.File(redirectInfo.filename)));
                            pb.redirectError(ProcessBuilder.Redirect.INHERIT);
                            pb.redirectInput(ProcessBuilder.Redirect.INHERIT);
                        } else {
                            // No redirection, inherit all streams
                            pb.inheritIO();
                        }
                        
                        Process process = pb.start();
                        process.waitFor();
                        return true;
                    }
                } catch (Exception e) {
                    // Ignore errors and continue to next directory
                }
            }
        }

        return false;
    }
}