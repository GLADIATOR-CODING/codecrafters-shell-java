import java.util.Scanner;

public class Main {
    public static void main(String[] args) throws Exception {
        Scanner scanner = new Scanner(System.in);
        while (true) {
            System.out.print(\"$ \");
            String input = scanner.nextLine();
            if (input.equals(\"exit\") || input.startsWith(\"exit \")) {
                break;
            } else if (input.startsWith(\"echo \")) {
                System.out.println(input.substring(5));
            } else if (input.startsWith(\"type \")) {
                String cmd = input.substring(5);
                if (cmd.equals(\"echo\") || cmd.equals(\"exit\") || cmd.equals(\"type\")) {
                    System.out.println(cmd + \" is a shell builtin\");
                } else {
                    String pathEnv = System.getenv(\"PATH\");
                    boolean found = false;
                    if (pathEnv != null) {
                        for (String path : pathEnv.split(java.io.File.pathSeparator)) {
                            java.io.File file = new java.io.File(path, cmd);
                            if (file.exists() && file.isFile() && file.canExecute()) {
                                System.out.println(cmd + \" is \" + file.getAbsolutePath());
                                found = true;
                                break;
                            }
                        }
                    }
                    if (!found) {
                        System.out.println(cmd + \": not found\");
                    }
                }
            } else {
                System.out.println(input + \": command not found\");
            }
        }
    }
}
