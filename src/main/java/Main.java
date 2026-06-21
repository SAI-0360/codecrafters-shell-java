import java.io.File;
import java.io.FileWriter;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;
import java.util.Set;


public class Main {

    static class Job {
        int number;
        Process process;
        String command;

        Job(int number, Process process, String command) {
            this.number = number;
            this.process = process;
            this.command = command;
        }
    }
    public static void main(String[] args) throws Exception {

        Scanner sc = new Scanner(System.in);

        Set<String> builtin = Set.of("echo", "exit", "type", "pwd", "cd", "jobs");
        String path = System.getenv("PATH");
        String current = System.getProperty("user.dir");

        List<Job> jobs = new ArrayList<>();

        while(true){
            
            reapJobs(jobs);

            System.out.print("$ ");
            String command = sc.nextLine();

            List<String> parts = parse(command);

            if (parts.contains("|")) {
                
                List<List<String>> commands = new ArrayList<>();
                List<String> currentCommand = new ArrayList<>();

                for (String part : parts) {

                    if (part.equals("|")) {
                        commands.add(currentCommand);
                        currentCommand = new ArrayList<>();
                    }
                    else {
                        currentCommand.add(part);
                    }
                }

                commands.add(currentCommand);

                List<ProcessBuilder> builders = new ArrayList<>();

                for (List<String> commandParts : commands) {

                    builders.add(
                            new ProcessBuilder(commandParts)
                                    .directory(new File(current))
                    );
                }

                boolean hasBuiltin = false;

                for (List<String> commandParts : commands) {

                    if (builtin.contains(commandParts.get(0))) {
                        hasBuiltin = true;
                        break;
                    }
                }

                if (!hasBuiltin) {

                    List<Process> processes =
                            ProcessBuilder.startPipeline(builders);

                    Process last =
                            processes.get(processes.size() - 1);

                    last.getInputStream().transferTo(System.out);

                    for (Process p : processes)
                        p.waitFor();
                }
                else{

                    int pipeIndex = parts.indexOf("|");

                    List<String> left = new ArrayList<>(parts.subList(0, pipeIndex));

                    List<String> right = new ArrayList<>(parts.subList(pipeIndex + 1, parts.size()));

                    boolean leftBuiltin = builtin.contains(left.get(0));

                    boolean rightBuiltin = builtin.contains(right.get(0));

                    if (!leftBuiltin && !rightBuiltin) {

                        ProcessBuilder pb1 = new ProcessBuilder(left);
                        ProcessBuilder pb2 = new ProcessBuilder(right);

                        pb1.directory(new File(current));
                        pb2.directory(new File(current));

                        List<Process> processes =
                                ProcessBuilder.startPipeline(List.of(pb1, pb2));

                        Process last = processes.get(processes.size() - 1);

                        last.getInputStream().transferTo(System.out);

                        for (Process p : processes)
                            p.waitFor();
                    }

                    else if (leftBuiltin && !rightBuiltin) {

                        String output = runBuiltin(left, builtin, path, current);

                        ProcessBuilder pb =
                                new ProcessBuilder(right);

                        pb.directory(new File(current));

                        Process p = pb.start();

                        p.getOutputStream().write(output.getBytes());
                        p.getOutputStream().close();

                        p.getInputStream().transferTo(System.out);

                        p.waitFor();
                    }

                    else if (!leftBuiltin && rightBuiltin) {

                        Process p = new ProcessBuilder(left)
                                .directory(new File(current))
                                .start();

                        String output =
                                new String(p.getInputStream().readAllBytes());

                        p.waitFor();

                        List<String> newRight =
                                new ArrayList<>(right);

                        newRight.add(output.trim());

                        System.out.print(
                                runBuiltin(newRight, builtin, path, current)
                        );
                    }

                    else {

                        String leftOutput =
                                runBuiltin(left, builtin, path, current);

                        List<String> newRight =
                                new ArrayList<>(right);

                        newRight.add(leftOutput.trim());

                        System.out.print(
                                runBuiltin(newRight, builtin, path, current)
                        );
                    }

                }

                continue;
            }
                       
            

            boolean background = false;

            if (!parts.isEmpty() && parts.get(parts.size() - 1).equals("&")) {
                background = true;
                parts.remove(parts.size() - 1);
            }

            if (parts.isEmpty())
                continue;

            int redirectIndex = -1;
            boolean stderrRedirect = false;
            boolean appendOutput = false;
            boolean appendError = false;

            if (parts.contains(">>")) {
                redirectIndex = parts.indexOf(">>");
                appendOutput = true;
            }

            else if (parts.contains("1>>")) {
                redirectIndex = parts.indexOf("1>>");
                appendOutput = true;
            }

            else if (parts.contains("2>>")) {
                redirectIndex = parts.indexOf("2>>");
                stderrRedirect = true;
                appendError = true;
            }

            else if (parts.contains("2>")) {
                redirectIndex = parts.indexOf("2>");
                stderrRedirect = true;
            }
            else if (parts.contains(">"))
                redirectIndex = parts.indexOf(">");

            else if (parts.contains("1>"))
                redirectIndex = parts.indexOf("1>");



            String outputFile = null;
            String errorFile = null;

            if (redirectIndex != -1) {

                if (stderrRedirect)
                    errorFile = parts.get(redirectIndex + 1);
                else
                    outputFile = parts.get(redirectIndex + 1);

                parts = new ArrayList<>(parts.subList(0, redirectIndex));

            }

            String cmd = parts.get(0);

            // exit
            if (cmd.equals("exit")) 
                break;

            // echo
            else if (cmd.equals("echo")) {
                if (errorFile != null) 
                    new PrintWriter(new FileWriter(errorFile, appendError)).close();

                String output = String.join(" ", parts.subList(1, parts.size()));

                if (outputFile == null)
                    System.out.println(output);

                else
                    try (PrintWriter pw = new PrintWriter(new FileWriter(outputFile, appendOutput))) {
                        pw.println(output);
                    }
            }

            // type
            else if(cmd.equals("type")){
                if (errorFile != null) 
                    new PrintWriter(new FileWriter(errorFile, appendError)).close();
                
                String str = parts.get(1);

                if (builtin.contains(str)) {
                    String output = str + " is a shell builtin";

                    if (outputFile == null)
                        System.out.println(output);

                    else
                        try (PrintWriter pw = new PrintWriter(new FileWriter(outputFile, appendOutput))) {
                            pw.println(output);
                        }

                    continue;
                }

                boolean found = false;

                for (String dir : path.split(File.pathSeparator)) {
                    File file = new File(dir, str);

                    if (file.exists() && file.canExecute()) {
                        System.out.println(str + " is " + file.getAbsolutePath());
                        found = true;
                        break;
                    }
                }

                if (!found) {
                    System.out.println(str + ": not found");
                }
            }

            //pwd
            else if (cmd.equals("pwd")){
                if (errorFile != null) 
                    new PrintWriter(new FileWriter(errorFile, appendError)).close();

                if (outputFile == null)
                    System.out.println(current);

                else{
                    try (PrintWriter pw = new PrintWriter(new FileWriter(outputFile, appendOutput))) {
                        pw.println(current);
                    }
                }
            }

            //cd
            else if (cmd.equals("cd")){
                if (errorFile != null) 
                    new PrintWriter(new FileWriter(errorFile, appendError)).close();

                String newPath;

                if (parts.size() == 1)
                    newPath = System.getenv("HOME");
                else
                    newPath = parts.get(1);

                if (newPath.equals("~"))
                    newPath = System.getenv("HOME");

                File target = new File(newPath);

                if (!target.isAbsolute())
                    target = new File(current, newPath);

                if (!target.exists())
                    System.out.println("cd: " + newPath + ": No such file or directory");

                else if (!target.isDirectory())
                    System.out.println("cd: " + newPath + ": Not a directory");

                else
                    current = target.getCanonicalPath();
            }

            //jobs
            else if (cmd.equals("jobs")) {

                List<Job> finished = new ArrayList<>();

                int n = jobs.size();

                for (int i = 0; i < n; i++) {

                    Job job = jobs.get(i);

                    char marker;

                    if (i == n - 1)
                        marker = '+';
                    else if (i == n - 2)
                        marker = '-';
                    else
                        marker = ' ';

                    if (job.process.isAlive()) {

                        System.out.printf(
                                "[%d]%c %-24s %s &%n",
                                job.number,
                                marker,
                                "Running",
                                job.command
                        );

                    } else {

                        System.out.printf(
                                "[%d]%c %-24s %s%n",
                                job.number,
                                marker,
                                "Done",
                                job.command
                        );

                        finished.add(job);
                    }
                }

                jobs.removeAll(finished);
            }

            // external cmds
            else {

                try {
                    ProcessBuilder pb = new ProcessBuilder(parts);
                    pb.directory(new File(current));
                    pb.inheritIO();

                    if (outputFile != null) {
                        if (appendOutput)
                            pb.redirectOutput(ProcessBuilder.Redirect.appendTo(new File(outputFile)));
                        else
                            pb.redirectOutput(new File(outputFile));
                    }
                    
                    if (errorFile != null) {
                        if (appendError)
                            pb.redirectError(
                                ProcessBuilder.Redirect.appendTo(new File(errorFile)));

                        else
                            pb.redirectError(new File(errorFile));
                    }

                    Process p = pb.start();

                    if (background) {
                        int jobNumber;

                        if (jobs.isEmpty())
                            jobNumber = 1;
                        else
                            jobNumber = jobs.get(jobs.size() - 1).number + 1;

                        jobs.add(new Job(jobNumber, p, String.join(" ", parts)));

                        System.out.println("[" + jobNumber + "] " + p.pid());

                    }
                    else {
                        p.waitFor();
                    }
                }
                catch (Exception e) {
                    System.out.println(cmd + ": command not found");
                }
            }
        }

        sc.close();
    }


    static List<String> parse(String cmd) {

        List<String> args = new ArrayList<>();
        StringBuilder currentWord = new StringBuilder();

        boolean singleQuotes = false;
        boolean doubleQuotes = false;
        boolean escape = false;

        for (int i = 0; i < cmd.length(); i++) {

            char c = cmd.charAt(i);

            if(escape){
                currentWord.append(c);
                escape = false;
            }

            else if (c == '\'' && !doubleQuotes) {
                singleQuotes = !singleQuotes;
            }
            else if(c == '\\'){
                if (singleQuotes) {
                    currentWord.append(c);
                }
                else if (doubleQuotes) {
                    // avoid going out of bounds
                    if (i + 1 < cmd.length()) {

                        char next = cmd.charAt(i + 1);

                        // only " and \ are escaped in this stage
                        if (next == '"' || next == '\\') {
                            currentWord.append(next);
                            i++;        // skip next character
                        }

                        else {
                            currentWord.append('\\');
                        }
                    }
                    else{
                        currentWord.append('\\');
                    }
                }
                else{
                    escape = true;
                }
            }

            else if(c == ' ' && !singleQuotes && !doubleQuotes) {

                if (currentWord.length() > 0) {
                    args.add(currentWord.toString());
                    currentWord.setLength(0);
                }
            }

            else if(c == '"' && !singleQuotes){
                doubleQuotes = !doubleQuotes;
            }

            else {
                currentWord.append(c);
            }
        }

        if (currentWord.length() > 0)
            args.add(currentWord.toString());

        return args;
    }

    static void reapJobs(List<Job> jobs) {

        List<Job> finished = new ArrayList<>();

        int n = jobs.size();

        for (int i = 0; i < n; i++) {

            Job job = jobs.get(i);

            char marker;

            if (i == n - 1)
                marker = '+';
            else if (i == n - 2)
                marker = '-';
            else
                marker = ' ';

            if (!job.process.isAlive()) {

                System.out.printf(
                        "[%d]%c %-24s %s%n",
                        job.number,
                        marker,
                        "Done",
                        job.command
                );

                finished.add(job);
            }
        }

        jobs.removeAll(finished);
    }

    static String runBuiltin(List<String> parts, Set<String> builtin, String path, String current) {

        String cmd = parts.get(0);

        if (cmd.equals("echo"))
            return String.join(" ", parts.subList(1, parts.size())) + "\n";

        if (cmd.equals("pwd"))
            return current + "\n";

        if (cmd.equals("type")) {

            String str = parts.get(1);

            if (builtin.contains(str))
                return str + " is a shell builtin\n";

            for (String dir : path.split(File.pathSeparator)) {

                File file = new File(dir, str);

                if (file.exists() && file.canExecute())
                    return str + " is " + file.getAbsolutePath() + "\n";
            }

            return str + ": not found\n";
        }

        return "";
    }
}

