import java.io.File;
import java.util.Scanner;
import java.util.Set;

public class Main {
    public static void main(String[] args) throws Exception {

        Scanner sc = new Scanner(System.in);
        Set<String> builtin = Set.of("echo", "exit", "type", "pwd");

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

                String path = System.getenv("PATH");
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
                System.out.println(System.getProperty("user.dir"));

            // external commands
            else {

                try {
                    ProcessBuilder pb = new ProcessBuilder(command.split(" "));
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