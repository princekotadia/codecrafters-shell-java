import java.util.Scanner;
import java.io.File;

public class Main {
    public static void main(String[] args) throws Exception {
        
        Scanner s = new Scanner(System.in);

        while(true){
            System.out.print("$ ");
            String command = s.nextLine();
            if(command.equals("exit")){
                System.exit(0);
            }
            
            else if(command.contains("type")){
                String cmd = command.substring(5);
                boolean flag = true;
                if(cmd.equals("echo") || cmd.equals("exit") || cmd.equals("type")){
                    System.out.println(cmd + " is a shell builtin");
                    flag = false;
                }
                else {
                    String path = System.getenv("PATH");

                    String[] dirs = path.split(":");

                    for(String dir : dirs){
                        File file = new File(dir, cmd);

                        if(file.exists() && file.canExecute()){
                            System.out.println(cmd + " is " +file.getAbsolutePath());
                            flag = false;
                            break;
                        }
                    }

                }

                if(flag){
                    System.out.println(cmd + ": not found");
                }

                continue;

            }

            else if(command.contains("echo")){
                System.out.println(command.substring(5));
                continue;
            }


            System.out.println(command + ": command not found");
        }
    }
}
