import java.util.ArrayList;
import java.util.Scanner;
import java.io.File;

public class Main {

    public static ArrayList<String> parse(String command) {
        ArrayList<String> argList = new ArrayList<>();
        StringBuilder curArg = new StringBuilder();
        boolean qt = false;
        boolean dqt = false;
        boolean backsl = false;

        for (int i = 0; i < command.length(); i++) {
            char ch = command.charAt(i);

            if (ch == '\\' && !backsl && !qt) {
                backsl = true;
                continue;
            }

            if (backsl) {
                curArg.append(ch);
                backsl = false;
                continue;
            }

            if (qt || dqt) {
                if (ch == '\'' && qt) {
                    qt = false;
                } else if (ch == '"' && dqt) {
                    dqt = false;
                } else {
                    curArg.append(ch);
                }
            } else {
                if (ch == '\'') {
                    qt = true;
                } else if (ch == '"') {
                    dqt = true;
                } else if (ch == ' ') {
                    if (curArg.length() > 0) {
                        argList.add(curArg.toString());
                        curArg.setLength(0);
                    }
                } else if (ch == '>') {
                    // Update: Now checking for both "1" (stdout) and "2" (stderr)
                    String prefix = curArg.toString();
                    if (prefix.equals("1") || prefix.equals("2")) {
                        argList.add(prefix + ">");
                        curArg.setLength(0);
                    } else {
                        if (curArg.length() > 0) {
                            argList.add(curArg.toString());
                            curArg.setLength(0);
                        }
                        argList.add(">");
                    }
                } else {
                    curArg.append(ch);
                }
            }
        }
        if (curArg.length() > 0) {
            argList.add(curArg.toString());
        }

        return argList;
    }

    public static void main(String[] args) throws Exception {

        Scanner s = new Scanner(System.in);
        String curWorkDirec = System.getProperty("user.dir");

        while (true) {
            System.out.print("$ ");
            String command = s.nextLine();
            if (command.trim().isEmpty())
                continue;

            ArrayList<String> parsedArgs = parse(command);
            if (parsedArgs.isEmpty())
                continue;

            String redirectFile = null;
            int redirectIndex = -1;
            String redirectType = null; // Used to track "out" vs "err"

            // 1. Detect >, 1>, or 2>
            for (int i = 0; i < parsedArgs.size(); i++) {
                String token = parsedArgs.get(i);
                if (token.equals(">") || token.equals("1>")) {
                    redirectIndex = i;
                    redirectType = "out";
                    break;
                } else if (token.equals("2>")) {
                    redirectIndex = i;
                    redirectType = "err";
                    break;
                }
            }

            // 2. Extract path & trim the parsed arguments
            if (redirectIndex != -1 && redirectIndex + 1 < parsedArgs.size()) {
                redirectFile = parsedArgs.get(redirectIndex + 1);
                parsedArgs = new ArrayList<>(parsedArgs.subList(0, redirectIndex));
            }

            if (parsedArgs.isEmpty())
                continue;
            String cmd = parsedArgs.get(0);

            // 3. Prepare the file (Retained the absolute path fix)
            File file = null;
            if (redirectFile != null) {
                File tempFile = new File(redirectFile);
                if (tempFile.isAbsolute()) {
                    file = tempFile;
                } else {
                    file = new File(curWorkDirec, redirectFile);
                }

                File parentDir = file.getParentFile();
                if (parentDir != null && !parentDir.exists()) {
                    parentDir.mkdirs();
                }

                // Unix creates/truncates the file *before* executing.
                // This ensures an empty file is made even if there are no errors!
                if (!file.exists()) {
                    file.createNewFile();
                }
            }

            String path = System.getenv("PATH");
            String[] dirs = (path != null) ? path.split(":") : new String[0];

            // 4. Command Execution Routing
            if (cmd.equals("exit")) {
                System.exit(0);
            } else if (cmd.equals("cd")) {
                if (parsedArgs.size() < 2)
                    continue;
                String dirArg = parsedArgs.get(1);
                File dirFile = new File(dirArg);

                if (dirArg.startsWith("~")) {
                    curWorkDirec = System.getenv("HOME");
                    continue;
                } else if (!dirFile.isAbsolute()) {
                    dirFile = new File(curWorkDirec, dirArg);
                }

                if (!dirFile.isDirectory()) {
                    System.out.println("cd: " + dirArg + ": No such file or directory");
                } else {
                    curWorkDirec = dirFile.getCanonicalPath();
                }
            } else if (cmd.equals("pwd") && redirectFile == null) {
                System.out.println(curWorkDirec);
            } else if (cmd.equals("type")) {
                if (parsedArgs.size() < 2)
                    continue;
                String targetCmd = parsedArgs.get(1);
                boolean found = false;
                if (targetCmd.equals("echo") || targetCmd.equals("exit") || targetCmd.equals("type")
                        || targetCmd.equals("pwd") || targetCmd.equals("cd")) {
                    System.out.println(targetCmd + " is a shell builtin");
                    found = true;
                } else {
                    for (String dir : dirs) {
                        File execFile = new File(dir, targetCmd);
                        if (execFile.exists() && execFile.canExecute()) {
                            System.out.println(targetCmd + " is " + execFile.getAbsolutePath());
                            found = true;
                            break;
                        }
                    }
                }
                if (!found) {
                    System.out.println(targetCmd + ": not found");
                }
            } else if (cmd.equals("echo") && redirectFile == null) {
                for (int i = 1; i < parsedArgs.size(); i++) {
                    System.out.print(parsedArgs.get(i) + (i == parsedArgs.size() - 1 ? "" : " "));
                }
                System.out.println();
            } else {
                // External Commands (cat, ls) AND Redirected built-ins (echo)
                boolean flag = false;
                for (String dir : dirs) {
                    File execFile = new File(dir, cmd);
                    if (execFile.exists() && execFile.canExecute()) {
                        ProcessBuilder pb = new ProcessBuilder(parsedArgs);
                        pb.directory(new File(curWorkDirec));

                        if (redirectFile != null) {
                            if ("out".equals(redirectType)) {
                                // Redirect stdout, inherit stderr to terminal
                                pb.redirectOutput(file);
                                pb.redirectError(ProcessBuilder.Redirect.INHERIT);
                            } else if ("err".equals(redirectType)) {
                                // Redirect stderr, inherit stdout to terminal
                                pb.redirectError(file);
                                pb.redirectOutput(ProcessBuilder.Redirect.INHERIT);
                            }
                        } else {
                            pb.inheritIO();
                        }

                        Process process = pb.start();
                        process.waitFor();
                        flag = true;
                        break;
                    }
                }
                if (!flag) {
                    System.out.println(cmd + ": command not found");
                }
            }
        }
    }
}