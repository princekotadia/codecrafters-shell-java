import java.util.Scanner;

public class Main {
    public static void main(String[] args) throws Exception {
        
        Scanner s = new Scanner(System.in);

        while(true){
            System.out.print("$ ");
            String command = s.nextLine();
            if(command.equals("exit")){
                break;
            }
            
            else if(command.contains("type")){
                String cmd = command.substring(5);
                command = cmd;
                if(cmd.equals("echo") || cmd.equals("exit") || cmd.equals("type")){
                    System.out.println(cmd + " is a shell builtin");
                    continue;
                }
            }

            else if(command.contains("echo")){
                System.out.println(command.substring(5));
                continue;
            }


            System.out.println(command + ": command not found");
        }
    }
}
