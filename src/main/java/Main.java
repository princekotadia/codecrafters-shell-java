import java.util.ArrayList;
import java.util.Scanner;
import java.io.File;

public class Main {

    public static ArrayList<String> parse(String command) {
        StringBuilder curArg = new StringBuilder();
        ArrayList<String> argList = new ArrayList<>();
        boolean qt = false;
        boolean dqt = false;
        boolean backsl = false;
        for (char ch : command.toCharArray()) {
            if(ch == '>' && !qt &&!dqt){
                argList.add(curArg.toString().trim());
                curArg.setLength(0);
                String st = command.substring(command.lastIndexOf(ch) + 1);
                argList.add(st.trim());
                break;
            }

            if (ch == '\\' && !backsl && !qt) {
                backsl = true;
                continue;
            }

            if(backsl){
                curArg.append(ch);
                backsl = false;
                continue;
            }

            if(qt || dqt){
                if(ch == '\'' && qt){
                    qt = false;
                }
                else if(ch == '"' && dqt){
                    dqt = false;
                }
                else{
                    curArg.append(ch);
                }
            }
            else{
                if (ch == '\'') {
                    qt = true;
                } 
                else if (ch == '"') {
                    dqt = true;
                }
                else if(ch == ' '){
                    if (curArg.length() == 0) {
                        continue;
                    }
                    argList.add(curArg.toString());
                    curArg.setLength(0);
                }
                else{
                    curArg.append(ch);
                }
            }
        }
        if (curArg.length() > 0) {
            argList.add(curArg.toString());
            curArg.setLength(0);
        }
        
        return argList;
    }

    public static void main(String[] args) throws Exception {

        Scanner s = new Scanner(System.in);
        String curWorkDirec = System.getProperty("user.dir");

        while (true) {
            System.out.print("$ ");
            String command = s.nextLine();
            String path = System.getenv("PATH");
            String[] dirs = path.split(":");
            // File damn = new File(".");

            if (command.equals("exit")) {
                System.exit(0);
            }

            else if (command.startsWith("echo")) {
                ArrayList<String> argList = parse(command.substring(5));

                for (String arg : argList) {
                    System.out.print(arg + " ");
                }
                System.out.println();
                continue;
            }

            else if(command.startsWith("cat")){
                ArrayList<String> argList = parse(command);

                ProcessBuilder pb = new ProcessBuilder(argList);

                pb.directory(new File(curWorkDirec));

                pb.inheritIO();
                Process process = pb.start();
                process.waitFor();
                continue;
            }

            else if (command.startsWith("type")) {
                String cmd = command.substring(5);
                boolean flag = true;
                if (cmd.equals("echo") || cmd.equals("exit") || cmd.equals("type") || cmd.equals("pwd")) {
                    System.out.println(cmd + " is a shell builtin");
                    flag = false;
                } else {

                    for (String dir : dirs) {
                        File file = new File(dir, cmd);

                        if (file.exists() && file.canExecute()) {
                            System.out.println(cmd + " is " + file.getAbsolutePath());
                            flag = false;
                            break;
                        }
                    }

                }

                if (flag) {
                    System.out.println(cmd + ": not found");
                }

                continue;

            }

            else if (command.contains("pwd")) {
                // File file = new File(".");
                System.out.println(curWorkDirec);
                continue;
            }

            else if (command.startsWith("cd")) {
                String cmd = command.substring(3);
                File file;
                if (cmd.startsWith(".")) {
                    file = new File(curWorkDirec, cmd);
                } else if (cmd.startsWith("~")) {
                    curWorkDirec = System.getenv("HOME");
                    continue;
                } else {
                    file = new File(cmd);
                }
                if (!file.isDirectory()) {
                    System.out.println("cd: " + cmd + ": No such file or directory");
                    continue;
                }
                curWorkDirec = file.getCanonicalPath();

                continue;
            }

            else if(command.contains(">")){
                ArrayList<String> output = parse(command);

                File file = new File(curWorkDirec, output.get(output.size() - 1));
                if (!file.exists()) {
                    file.createNewFile();
                }

                ProcessBuilder pb = new ProcessBuilder(output);
                pb.directory(new File(curWorkDirec));
                pb.redirectOutput(file);

                Process process = pb.start();
                process.waitFor();
                continue;
            }

            else {
                ArrayList<String> cmds = parse(command);
                boolean flag = false;

                for (String dir : dirs) {
                    File file = new File(dir, cmds.get(0));

                    if (file.exists() && file.canExecute()) {
                        ProcessBuilder pb = new ProcessBuilder(cmds);
                        pb.directory(new File(curWorkDirec));
                        pb.inheritIO();

                        Process process = pb.start();
                        process.waitFor();
                        flag = true;
                        break;
                    }
                }
                if (flag)
                    continue;
            }

            System.out.println(command + ": command not found");
        }
    }
}
