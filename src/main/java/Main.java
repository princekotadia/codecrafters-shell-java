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

            if(command.contains("echo")){
                System.out.println(command.substring(5));
                continue;
            }
            
            System.out.println(command + ": command not found");
        }
    }
}
