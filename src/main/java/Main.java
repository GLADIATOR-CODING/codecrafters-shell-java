import java.util.*;
import java.io.File;

public class Main {
    private static String currentDirectory = System.getProperty("user.dir");

    public static void main(String[] args) throws Exception {
        Scanner scanner = new Scanner(System.in);
        while (true) {
            System.out.print("$ ");
            String input = scanner.nextLine();
            List<String> parsedArgs = parseArguments(input);
            if (parsedArgs.isEmpty()) {
                continue;
            }
            
            String cmd = parsedArgs.get(0);
            if (cmd.equals("exit")) {
                break;
            } else if (cmd.equals("echo")) {
                System.out.println(String.join(" ", parsedArgs.subList(1, parsedArgs.size())));
            } else if (cmd.equals("pwd")) {
                System.out.println(currentDirectory);
            } else if (cmd.equals("cd")) {
                String targetDir = parsedArgs.size() > 1 ? parsedArgs.get(1) : "~";
                if (targetDir.equals("~") || targetDir.startsWith("~/")) {
                    String home = System.getenv("HOME");
                    if (home == null) {
                        home = System.getProperty("user.home");
                    }
                    targetDir = targetDir.equals("~") ? home : home + targetDir.substring(1);
                }
                java.io.File dir;
                if (targetDir.startsWith("/")) {
                    dir = new java.io.File(targetDir);
                } else {
                    dir = new java.io.File(currentDirectory, targetDir);
                }
                if (dir.exists() && dir.isDirectory()) {
                    try {
                        currentDirectory = dir.getCanonicalPath();
                    } catch (Exception e) {
                        currentDirectory = dir.getAbsolutePath();
                    }
                } else {
                    System.out.println("cd: " + (parsedArgs.size() > 1 ? parsedArgs.get(1) : "~") + ": No such file or directory");
                }
            } else if (cmd.equals("type")) {
                if (parsedArgs.size() > 1) {
                    String target = parsedArgs.get(1);
                    if (target.equals("echo") || target.equals("exit") || target.equals("type") || target.equals("pwd") || target.equals("cd")) {
                        System.out.println(target + " is a shell builtin");
                    } else {
                        String path = getExecutablePath(target);
                        if (path != null) {
                            System.out.println(target + " is " + path);
                        } else {
                            System.out.println(target + ": not found");
                        }
                    }
                }
            } else {
                String path = getExecutablePath(cmd);
                if (path != null) {
                    try {
                        Process p = new ProcessBuilder(parsedArgs)
                            .directory(new java.io.File(currentDirectory))
                            .inheritIO()
                            .start();
                        p.waitFor();
                    } catch (Exception e) {
                        System.out.println(cmd + ": command not found");
                    }
                } else {
                    System.out.println(cmd + ": command not found");
                }
            }
        }
    }

    private static List<String> parseArguments(String input) {
        List<String> args = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean inSingleQuotes = false;
        boolean inDoubleQuotes = false;
        boolean hasChars = false;

        for (int i = 0; i < input.length(); i++) {
            char c = input.charAt(i);
            if (c == '\\') {
                if (!inSingleQuotes && !inDoubleQuotes) {
                    if (i + 1 < input.length()) {
                        i++;
                        current.append(input.charAt(i));
                        hasChars = true;
                    }
                } else if (inDoubleQuotes) {
                    if (i + 1 < input.length()) {
                        char next = input.charAt(i + 1);
                        if (next == '"' || next == '\\' || next == '$' || next == '`') {
                            i++;
                            current.append(next);
                            hasChars = true;
                        } else {
                            current.append(c);
                            hasChars = true;
                        }
                    } else {
                        current.append(c);
                        hasChars = true;
                    }
                } else {
                    current.append(c);
                    hasChars = true;
                }
            } else if (c == '\'' && !inDoubleQuotes) {
                inSingleQuotes = !inSingleQuotes;
                hasChars = true;
            } else if (c == '"' && !inSingleQuotes) {
                inDoubleQuotes = !inDoubleQuotes;
                hasChars = true;
            } else if (c == ' ' && !inSingleQuotes && !inDoubleQuotes) {
                if (current.length() > 0 || hasChars) {
                    args.add(current.toString());
                    current.setLength(0);
                    hasChars = false;
                }
            } else {
                current.append(c);
            }
        }
        if (current.length() > 0 || hasChars) {
            args.add(current.toString());
        }
        return args;
    }

    private static String getExecutablePath(String cmd) {
        String pathEnv = System.getenv("PATH");
        if (pathEnv != null) {
            for (String path : pathEnv.split(java.io.File.pathSeparator)) {
                java.io.File file = new java.io.File(path, cmd);
                if (file.exists() && file.isFile() && file.canExecute()) {
                    return file.getAbsolutePath();
                }
            }
        }
        return null;
    }
}
