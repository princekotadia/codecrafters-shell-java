import java.util.ArrayList;
import java.util.Scanner;
import java.io.File;

public class Main {

    static class Job {
        int id;
        Process process;
        String command;

        public Job(int id, Process process, String command) {
            this.id = id;
            this.process = process;
            this.command = command;
        }
    }

    
    static ArrayList<Job> backgroundJobs = new ArrayList<>();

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
                    
                    boolean isAppend = (i + 1 < command.length() && command.charAt(i + 1) == '>');
                    if (isAppend) {
                        i++; 
                    }
                    String op = isAppend ? ">>" : ">";

                    String prefix = curArg.toString();
                    if (prefix.equals("1") || prefix.equals("2")) {
                        argList.add(prefix + op);
                        curArg.setLength(0);
                    } else {
                        if (curArg.length() > 0) {
                            argList.add(curArg.toString());
                            curArg.setLength(0);
                        }
                        argList.add(op);
                    } 
                } else if (ch == '&') {
                    if (curArg.length() > 0) {
                        argList.add(curArg.toString());
                        curArg.setLength(0);
                    }
                    argList.add("&");
                } else if (ch == '|') {
                    if (curArg.length() > 0) {
                        argList.add(curArg.toString());
                        curArg.setLength(0);
                    }
                    argList.add("|");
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

    public static void checkAndReapJobs(boolean printRunning) {
        Job plusJob = null;
        Job minusJob = null;

        for (int i = backgroundJobs.size() - 1; i >= 0; i--) {
            Job j = backgroundJobs.get(i);
            if (plusJob == null) {
                plusJob = j;
            } else if (minusJob == null) {
                minusJob = j;
                break;
            }
        }

        ArrayList<Job> keptJobs = new ArrayList<>();

        for (Job job : backgroundJobs) {
            char marker = ' ';
            if (job == plusJob) {
                marker = '+';
            } else if (job == minusJob) {
                marker = '-';
            }

            if (job.process.isAlive()) {
                if (printRunning) {
                    System.out.printf("[%d]%c  %-24s%s\n", job.id, marker, "Running", job.command);
                }
                keptJobs.add(job);
            } else {
                
                String displayCmd = job.command.trim();
                if (displayCmd.endsWith("&")) {
                    displayCmd = displayCmd.substring(0, displayCmd.length() - 1).trim();
                }
                System.out.printf("[%d]%c  %-24s%s\n", job.id, marker, "Done", displayCmd);
            }
        }

        backgroundJobs = keptJobs;
    }
    public static void main(String[] args) throws Exception {

        Scanner s = new Scanner(System.in);
        String curWorkDirec = System.getProperty("user.dir");

        while (true) {
            checkAndReapJobs(false);

            System.out.print("$ ");
            String command = s.nextLine();
            if (command.trim().isEmpty())
                continue;

            ArrayList<String> parsedArgs = parse(command);
            if (parsedArgs.isEmpty())
                continue;

            
            boolean runInBackground = false;
            if (parsedArgs.get(parsedArgs.size() - 1).equals("&")) {
                runInBackground = true;
                parsedArgs.remove(parsedArgs.size() - 1);
            }
            if (parsedArgs.isEmpty())
                continue;

            String redirectFile = null;
            int redirectIndex = -1;
            String redirectType = null; 

            for (int i = 0; i < parsedArgs.size(); i++) {
                String token = parsedArgs.get(i);
                if (token.equals(">") || token.equals("1>")) {
                    redirectIndex = i;
                    redirectType = "out";
                    break;
                } else if (token.equals(">>") || token.equals("1>>")) {
                    redirectIndex = i;
                    redirectType = "append";
                    break;
                } else if (token.equals("2>")) {
                    redirectIndex = i;
                    redirectType = "err";
                    break;
                } else if (token.equals("2>>")) {
                    redirectIndex = i;
                    redirectType = "err-append";
                    break;
                }
            }

            if (redirectIndex != -1 && redirectIndex + 1 < parsedArgs.size()) {
                redirectFile = parsedArgs.get(redirectIndex + 1);
                parsedArgs = new ArrayList<>(parsedArgs.subList(0, redirectIndex));
            }

            String path = System.getenv("PATH");
            String[] dirs = (path != null) ? path.split(":") : new String[0];

            if (parsedArgs.isEmpty())
                continue;

            
            int pipeIndex = -1;
            for (int i = 0; i < parsedArgs.size(); i++) {
                if (parsedArgs.get(i).equals("|")) {
                    pipeIndex = i;
                    break;
                }
            }

            if (pipeIndex != -1) {
                ArrayList<String> leftArgs = new ArrayList<>(parsedArgs.subList(0, pipeIndex));
                ArrayList<String> rightArgs = new ArrayList<>(parsedArgs.subList(pipeIndex + 1, parsedArgs.size()));

                
                for (String dir : dirs) {
                    if (new File(dir, leftArgs.get(0)).exists()) {
                        leftArgs.set(0, new File(dir, leftArgs.get(0)).getAbsolutePath());
                        break;
                    }
                }
                for (String dir : dirs) {
                    if (new File(dir, rightArgs.get(0)).exists()) {
                        rightArgs.set(0, new File(dir, rightArgs.get(0)).getAbsolutePath());
                        break;
                    }
                }

                try {
                    ProcessBuilder pb1 = new ProcessBuilder(leftArgs).directory(new File(curWorkDirec));
                    ProcessBuilder pb2 = new ProcessBuilder(rightArgs).directory(new File(curWorkDirec));

                    
                    pb1.redirectError(ProcessBuilder.Redirect.INHERIT);

                    
                    if (redirectFile != null) {
                        if ("out".equals(redirectType)) {
                            pb2.redirectOutput(file);
                            pb2.redirectError(ProcessBuilder.Redirect.INHERIT);
                        } else if ("append".equals(redirectType)) {
                            pb2.redirectOutput(ProcessBuilder.Redirect.appendTo(file));
                            pb2.redirectError(ProcessBuilder.Redirect.INHERIT);
                        } else if ("err".equals(redirectType)) {
                            pb2.redirectError(file);
                            pb2.redirectOutput(ProcessBuilder.Redirect.INHERIT);
                        } else if ("err-append".equals(redirectType)) {
                            pb2.redirectError(ProcessBuilder.Redirect.appendTo(file));
                            pb2.redirectOutput(ProcessBuilder.Redirect.INHERIT);
                        }
                    } else {
                        pb2.inheritIO();
                    }

                    ArrayList<ProcessBuilder> builders = new ArrayList<>();
                    builders.add(pb1);
                    builders.add(pb2);

                    java.util.List<Process> processes = ProcessBuilder.startPipeline(builders);
                    Process lastProcess = processes.get(processes.size() - 1);

                    if (runInBackground) {
                        int newJobId = 1;
                        for (Job j : backgroundJobs) {
                            if (j.id >= newJobId)
                                newJobId = j.id + 1;
                        }
                        System.out.println("[" + newJobId + "] " + lastProcess.pid());
                        backgroundJobs.add(new Job(newJobId, lastProcess, command));
                    } else {
                        lastProcess.waitFor();
                    }
                } catch (Exception e) {
                    System.out.println("pipeline execution failed");
                }

                continue;
            }

            String cmd = parsedArgs.get(0);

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

                if (!file.exists()) {
                    file.createNewFile();
                }
            }

            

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
                        || targetCmd.equals("pwd") || targetCmd.equals("cd") || targetCmd.equals("jobs")) {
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
            } else if (cmd.equals("jobs")) {
                checkAndReapJobs(true);
            } else {
                boolean flag = false;
                for (String dir : dirs) {
                    File execFile = new File(dir, cmd);
                    if (execFile.exists() && execFile.canExecute()) {
                        ProcessBuilder pb = new ProcessBuilder(parsedArgs);
                        pb.directory(new File(curWorkDirec));

                        if (redirectFile != null) {
                            if ("out".equals(redirectType)) {
                                pb.redirectOutput(file);
                                pb.redirectError(ProcessBuilder.Redirect.INHERIT);
                            } else if ("append".equals(redirectType)) {
                                pb.redirectOutput(ProcessBuilder.Redirect.appendTo(file));
                                pb.redirectError(ProcessBuilder.Redirect.INHERIT);
                            } else if ("err".equals(redirectType)) {
                                pb.redirectError(file);
                                pb.redirectOutput(ProcessBuilder.Redirect.INHERIT);
                            } else if ("err-append".equals(redirectType)) {
                                // Append stderr, inherit stdout
                                pb.redirectError(ProcessBuilder.Redirect.appendTo(file));
                                pb.redirectOutput(ProcessBuilder.Redirect.INHERIT);
                            }
                        } else {
                            pb.inheritIO();
                        }

                        Process process = pb.start();
                        if (runInBackground) {
                            
                            int newJobId = 1;
                            for (Job j : backgroundJobs) {
                                if (j.id >= newJobId) {
                                    newJobId = j.id + 1;
                                }
                            }

                            
                            System.out.println("[" + newJobId + "] " + process.pid());
                            backgroundJobs.add(new Job(newJobId, process, command));
                        } else {
                            process.waitFor();
                        }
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