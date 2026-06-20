import java.util.*;
import java.io.File;

public class Main {
    private static String currentDirectory = System.getProperty("user.dir");

    public static void main(String[] args) throws Exception {
        boolean isRaw = false;
        try {
            ProcessBuilder pb = new ProcessBuilder("/bin/sh", "-c", "stty -icanon -echo < /dev/tty 2>/dev/null");
            Process p = pb.start();
            if (p.waitFor() == 0) {
                isRaw = true;
            }
        } catch (Exception e) {
            // Ignore
        }

        try {
            StringBuilder currentLine = new StringBuilder();
            String lastTabLine = "";
            int tabCount = 0;
            
            System.out.print("$ ");
            System.out.flush();
            while (true) {
                int key = System.in.read();
                if (key == -1) {
                    break;
                }
                char c = (char) key;
                if (c == '\n' || c == '\r') {
                    tabCount = 0;
                    lastTabLine = "";
                    String input = currentLine.toString();
                    System.out.print("\n");
                    System.out.flush();
                    
                    if (processInput(input)) {
                        break;
                    }
                    
                    currentLine.setLength(0);
                    System.out.print("$ ");
                    System.out.flush();
                } else if (c == '\t') {
                    String lineSoFar = currentLine.toString();
                    if (!lineSoFar.contains(" ")) {
                        Set<String> matches = getMatchingCommands(lineSoFar);
                        if (matches.isEmpty()) {
                            System.out.print("\007");
                            System.out.flush();
                            tabCount = 0;
                            lastTabLine = "";
                        } else if (matches.size() == 1) {
                            String match = matches.iterator().next();
                            String completion = match.substring(lineSoFar.length()) + " ";
                            currentLine.append(completion);
                            System.out.print(completion);
                            System.out.flush();
                            tabCount = 0;
                            lastTabLine = "";
                        } else {
                            String lcp = getLongestCommonPrefix(matches);
                            if (lcp.length() > lineSoFar.length()) {
                                String completion = lcp.substring(lineSoFar.length());
                                currentLine.append(completion);
                                System.out.print(completion);
                                System.out.flush();
                                tabCount = 0;
                                lastTabLine = "";
                            } else {
                                if (lineSoFar.equals(lastTabLine)) {
                                    tabCount++;
                                } else {
                                    tabCount = 1;
                                    lastTabLine = lineSoFar;
                                }
                                
                                if (tabCount == 1) {
                                    System.out.print("\007");
                                    System.out.flush();
                                } else if (tabCount >= 2) {
                                    System.out.print("\n" + String.join("  ", matches) + "\n");
                                    System.out.print("$ " + lineSoFar);
                                    System.out.flush();
                                }
                            }
                        }
                    } else {
                        // Filename completion
                        int lastSpaceIdx = lineSoFar.lastIndexOf(' ');
                        String prefixPath = lineSoFar.substring(lastSpaceIdx + 1);
                        
                        String dirPath;
                        String filePrefix;
                        if (prefixPath.contains("/")) {
                            int lastSlashIdx = prefixPath.lastIndexOf('/');
                            dirPath = prefixPath.substring(0, lastSlashIdx + 1);
                            filePrefix = prefixPath.substring(lastSlashIdx + 1);
                        } else {
                            dirPath = "";
                            filePrefix = prefixPath;
                        }
                        
                        java.io.File searchDir = new java.io.File(dirPath);
                        if (!searchDir.isAbsolute()) {
                            searchDir = new java.io.File(currentDirectory, dirPath);
                        }
                        
                        List<String> matches = new ArrayList<>();
                        java.io.File[] files = searchDir.listFiles();
                        if (files != null) {
                            for (java.io.File f : files) {
                                String name = f.getName();
                                if (name.startsWith(filePrefix)) {
                                    matches.add(name);
                                }
                            }
                        }
                        
                        if (matches.isEmpty()) {
                            System.out.print("\007");
                            System.out.flush();
                            tabCount = 0;
                            lastTabLine = "";
                        } else if (matches.size() == 1) {
                            String matchName = matches.get(0);
                            java.io.File matchFile = new java.io.File(searchDir, matchName);
                            String completedPath = dirPath + matchName;
                            String completion;
                            if (matchFile.isDirectory()) {
                                completion = (completedPath + "/").substring(prefixPath.length());
                            } else {
                                completion = completedPath.substring(prefixPath.length()) + " ";
                            }
                            currentLine.append(completion);
                            System.out.print(completion);
                            System.out.flush();
                            tabCount = 0;
                            lastTabLine = "";
                        } else {
                            String lcp = getLongestCommonPrefix(matches);
                            if (lcp.length() > filePrefix.length()) {
                                String completedPath = dirPath + lcp;
                                String completion = completedPath.substring(prefixPath.length());
                                currentLine.append(completion);
                                System.out.print(completion);
                                System.out.flush();
                                tabCount = 0;
                                lastTabLine = "";
                            } else {
                                if (lineSoFar.equals(lastTabLine)) {
                                    tabCount++;
                                } else {
                                    tabCount = 1;
                                    lastTabLine = lineSoFar;
                                }
                                
                                if (tabCount == 1) {
                                    System.out.print("\007");
                                    System.out.flush();
                                } else if (tabCount >= 2) {
                                    List<String> formattedMatches = new ArrayList<>();
                                    Collections.sort(matches);
                                    for (String m : matches) {
                                        java.io.File f = new java.io.File(searchDir, m);
                                        if (f.isDirectory()) {
                                            formattedMatches.add(m + "/");
                                        } else {
                                            formattedMatches.add(m);
                                        }
                                    }
                                    System.out.print("\n" + String.join("  ", formattedMatches) + "\n");
                                    System.out.print("$ " + lineSoFar);
                                    System.out.flush();
                                }
                            }
                        }
                    }
                } else if (key == 127 || key == 8) {
                    tabCount = 0;
                    lastTabLine = "";
                    if (currentLine.length() > 0) {
                        currentLine.setLength(currentLine.length() - 1);
                        System.out.print("\b \b");
                        System.out.flush();
                    }
                } else {
                    tabCount = 0;
                    lastTabLine = "";
                    currentLine.append(c);
                    System.out.print(c);
                    System.out.flush();
                }
            }
        } finally {
            if (isRaw) {
                try {
                    new ProcessBuilder("/bin/sh", "-c", "stty icanon echo < /dev/tty 2>/dev/null").start().waitFor();
                } catch (Exception e) {
                }
            }
        }
    }

    private static String getLongestCommonPrefix(Collection<String> strings) {
        if (strings == null || strings.isEmpty()) {
            return "";
        }
        Iterator<String> it = strings.iterator();
        String prefix = it.next();
        while (it.hasNext()) {
            String s = it.next();
            int minLen = Math.min(prefix.length(), s.length());
            int i = 0;
            while (i < minLen && prefix.charAt(i) == s.charAt(i)) {
                i++;
            }
            prefix = prefix.substring(0, i);
            if (prefix.isEmpty()) {
                break;
            }
        }
        return prefix;
    }

    private static Set<String> getMatchingCommands(String prefix) {
        Set<String> matches = new TreeSet<>();
        
        List<String> builtins = List.of("echo", "exit", "pwd", "type", "cd");
        for (String b : builtins) {
            if (b.startsWith(prefix)) {
                matches.add(b);
            }
        }
        
        String pathEnv = System.getenv("PATH");
        if (pathEnv != null) {
            for (String path : pathEnv.split(java.io.File.pathSeparator)) {
                java.io.File dir = new java.io.File(path);
                if (dir.exists() && dir.isDirectory()) {
                    java.io.File[] files = dir.listFiles();
                    if (files != null) {
                        for (java.io.File f : files) {
                            if (f.isFile() && f.canExecute()) {
                                String name = f.getName();
                                if (name.startsWith(prefix)) {
                                    matches.add(name);
                                }
                            }
                        }
                    }
                }
            }
        }
        return matches;
    }

    private static boolean processInput(String input) {
        List<String> parsedArgs = parseArguments(input);
        if (parsedArgs.isEmpty()) {
            return false;
        }
        
        // Extract redirection
        List<String> cmdArgs = new ArrayList<>();
        java.io.File stdoutFile = null;
        java.io.File stderrFile = null;
        boolean appendOut = false;
        boolean appendErr = false;

        for (int i = 0; i < parsedArgs.size(); i++) {
            String arg = parsedArgs.get(i);
            if (arg.equals(">>") || arg.equals("1>>")) {
                if (i + 1 < parsedArgs.size()) {
                    stdoutFile = resolveFile(parsedArgs.get(i + 1));
                    appendOut = true;
                    i++;
                }
            } else if (arg.startsWith(">>") && arg.length() > 2) {
                stdoutFile = resolveFile(arg.substring(2));
                appendOut = true;
            } else if (arg.startsWith("1>>") && arg.length() > 3) {
                stdoutFile = resolveFile(arg.substring(3));
                appendOut = true;
            } else if (arg.equals(">") || arg.equals("1>")) {
                if (i + 1 < parsedArgs.size()) {
                    stdoutFile = resolveFile(parsedArgs.get(i + 1));
                    appendOut = false;
                    i++;
                }
            } else if (arg.startsWith(">") && arg.length() > 1) {
                stdoutFile = resolveFile(arg.substring(1));
                appendOut = false;
            } else if (arg.startsWith("1>") && arg.length() > 2) {
                stdoutFile = resolveFile(arg.substring(2));
                appendOut = false;
            } else if (arg.equals("2>>")) {
                if (i + 1 < parsedArgs.size()) {
                    stderrFile = resolveFile(parsedArgs.get(i + 1));
                    appendErr = true;
                    i++;
                }
            } else if (arg.startsWith("2>>") && arg.length() > 3) {
                stderrFile = resolveFile(arg.substring(3));
                appendErr = true;
            } else if (arg.equals("2>")) {
                if (i + 1 < parsedArgs.size()) {
                    stderrFile = resolveFile(parsedArgs.get(i + 1));
                    appendErr = false;
                    i++;
                }
            } else if (arg.startsWith("2>") && arg.length() > 2) {
                stderrFile = resolveFile(arg.substring(2));
                appendErr = false;
            } else {
                cmdArgs.add(arg);
            }
        }

        if (cmdArgs.isEmpty()) {
            return false;
        }
        String cmd = cmdArgs.get(0);
        
        // Set up outStream and errStream for builtins
        java.io.PrintStream outStream = System.out;
        if (stdoutFile != null) {
            try {
                outStream = new java.io.PrintStream(new java.io.FileOutputStream(stdoutFile, appendOut));
            } catch (Exception e) {
                System.err.println("Failed to redirect output: " + e.getMessage());
            }
        }
        java.io.PrintStream errStream = System.err;
        if (stderrFile != null) {
            try {
                errStream = new java.io.PrintStream(new java.io.FileOutputStream(stderrFile, appendErr));
            } catch (Exception e) {
                System.err.println("Failed to redirect error: " + e.getMessage());
            }
        }

        try {
            if (cmd.equals("exit")) {
                return true;
            } else if (cmd.equals("echo")) {
                outStream.println(String.join(" ", cmdArgs.subList(1, cmdArgs.size())));
            } else if (cmd.equals("pwd")) {
                outStream.println(currentDirectory);
            } else if (cmd.equals("cd")) {
                String targetDir = cmdArgs.size() > 1 ? cmdArgs.get(1) : "~";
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
                    errStream.println("cd: " + (cmdArgs.size() > 1 ? cmdArgs.get(1) : "~") + ": No such file or directory");
                }
            } else if (cmd.equals("type")) {
                if (cmdArgs.size() > 1) {
                    String target = cmdArgs.get(1);
                    if (target.equals("echo") || target.equals("exit") || target.equals("type") || target.equals("pwd") || target.equals("cd")) {
                        outStream.println(target + " is a shell builtin");
                    } else {
                        String path = getExecutablePath(target);
                        if (path != null) {
                            outStream.println(target + " is " + path);
                        } else {
                            outStream.println(target + ": not found");
                        }
                    }
                }
            } else {
                String path = getExecutablePath(cmd);
                if (path != null) {
                    try {
                        ProcessBuilder pb = new ProcessBuilder(cmdArgs)
                            .directory(new java.io.File(currentDirectory));
                        if (stdoutFile != null) {
                            if (appendOut) {
                                pb.redirectOutput(ProcessBuilder.Redirect.appendTo(stdoutFile));
                            } else {
                                pb.redirectOutput(stdoutFile);
                            }
                        } else {
                            pb.redirectOutput(ProcessBuilder.Redirect.INHERIT);
                        }
                        if (stderrFile != null) {
                            if (appendErr) {
                                pb.redirectError(ProcessBuilder.Redirect.appendTo(stderrFile));
                            } else {
                                pb.redirectError(stderrFile);
                            }
                        } else {
                            pb.redirectError(ProcessBuilder.Redirect.INHERIT);
                        }
                        pb.redirectInput(ProcessBuilder.Redirect.INHERIT);
                        Process p = pb.start();
                        p.waitFor();
                    } catch (Exception e) {
                        errStream.println(cmd + ": command not found");
                    }
                } else {
                    errStream.println(cmd + ": command not found");
                }
            }
        } finally {
            if (outStream != System.out) {
                outStream.close();
            }
            if (errStream != System.err) {
                errStream.close();
            }
        }
        return false;
    }

    private static java.io.File resolveFile(String path) {
        java.io.File f = new java.io.File(path);
        if (!f.isAbsolute()) {
            f = new java.io.File(currentDirectory, path);
        }
        return f;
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
