import java.io.File;
import java.util.Scanner;
import java.util.Set;

public class Main {
    public static void main(String[] args) throws Exception {

        Scanner sc = new Scanner(System.in);
        Set<String> builtin = Set.of("echo", "exit", "type", "pwd");
        String path = System.getenv("PATH");
        String current = System.getProperty("user.dir");


        while(true){
            System.out.print("$ ");
            String command = sc.nextLine();

            // exit
            if (command.equals("exit")) 
                break;

            // echo
            else if (command.startsWith("echo "))
                System.out.println(command.substring(5));

            // type
            else if(command.startsWith("type ")){

                String str = command.substring(5);

                if (builtin.contains(str)) {
                    System.out.println(str + " is a shell builtin");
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
            else if (command.equals("pwd"))
                System.out.println(current);

            //cd
            else if (command.startsWith("cd")){
                String newPath;

                if (command.equals("cd"))
                    newPath = System.getProperty("user.home");
                else
                    newPath = command.substring(3);

                if (newPath.equals("~"))
                    newPath = System.getProperty("user.home");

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

            // external commands
            else {

                try {
                    ProcessBuilder pb = new ProcessBuilder(command.split(" "));
                    pb.directory(new File(current));
                    pb.inheritIO();

                    Process p = pb.start();
                    p.waitFor();
                }
                catch (Exception e) {
                    System.out.println(command + ": command not found");
                }
            }
        }

        sc.close();
    }
}