import java.util.Scanner;
import java.util.Set;
public class Main {
    public static void main(String[] args) throws Exception {
        // TODO: Uncomment the code below to pass the first stage
        Set<String> builtin = Set.of("echo", "exit", "type");
        while(true){
            System.out.print("$ ");
            Scanner sc = new Scanner(System.in);
            String command = sc.nextLine();

            if(command.equals("exit"))
                break;

            if(command.startsWith("echo"))
                System.out.println(command.substring(5));

            if(command.startsWith("type")){
                String str = command.substring(5);
                if(builtin.contains(str))
                    System.out.println(str + " is a shell builtin");
                else
                    System.out.println(command + ": command not found");
            }

                
            else
                System.out.println(command + ": command not found");
            
        }
    }
}
