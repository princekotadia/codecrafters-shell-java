import java.util.Scanner;

public class Main {
    public static void main(String[] args) throws Exception {
        
        Scanner s = new Scanner(System.in);

        while(true){
            System.out.print("$ ");
            String command = s.next();
            if(command.equals("exit")){
                break;
            }
            System.out.println(command + ": command not found");
        }
    }
}
