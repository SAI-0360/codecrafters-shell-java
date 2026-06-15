import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;
import java.util.Set;

public class Main {
    public static void main(String[] args) throws Exception {
        // TODO: Uncomment the code below to pass the first stage
        Scanner sc = new Scanner(System.in);
        Set<String> builtin = Set.of("echo", "exit", "type");
        while(true){
            System.out.print("$ ");
            String command = sc.nextLine();

            if(command.equals("exit"))
                break;

            if(command.startsWith("echo"))
                System.out.println(command.substring(5));

            else if(command.startsWith("type")){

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

                if (!found) 
                    System.out.println(str + ": not found");
                
            }

            else{

                String[] parts = command.split(" ");
                String executable = parts[0];

                String path = System.getenv("PATH");
                String fullPath = null;

                for (String dir : path.split(File.pathSeparator)) {
                    File file = new File(dir, executable);

                    if (file.exists() && file.canExecute()) {
                        fullPath = file.getAbsolutePath();
                        break;
                    }
                }

                if (fullPath == null)
                    System.out.println(command + ": command not found");
            
                else {
                    List<String> cmd = new ArrayList<>();
                    cmd.add(fullPath);

                    for (int i = 1; i < parts.length; i++) {
                        cmd.add(parts[i]);
                    }

                    ProcessBuilder pb = new ProcessBuilder(cmd);
                    pb.inheritIO();

                    Process p = pb.start();
                    p.waitFor();
                }

            }    
        }
    }
}
