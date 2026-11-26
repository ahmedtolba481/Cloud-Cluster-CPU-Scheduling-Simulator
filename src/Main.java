import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

public class Main {
    public static void main(String[] args) {
        Scanner input = new Scanner(System.in);
        List<Process> processes = new ArrayList<>();
        int quantum = 3;
        int cs = 0;
        System.out.println("                   CPU simulator       ");
        System.out.println("================================================");
        System.out.println("1. Test Case 1");
        System.out.println("2. Test Case 2");
        System.out.println("3. Enter it by yourself");
        System.out.print("Choose: ");
        int choice = input.nextInt();
        switch (choice) {
            case 1:
                processes.add(new Process(1, 0, 4, 2));
                processes.add(new Process(2, 1, 7, 3));
                processes.add(new Process(3, 3, 2, 1));
                cs = 0;
                break;

            case 2:
                processes.add(new Process(1, 0, 5, 4));
                processes.add(new Process(2, 1, 6, 2));
                processes.add(new Process(3, 4, 4, 3));
                cs = 1;
                break;

            case 3:
                System.out.print("Enter number of processes: ");
                int numberOfProcesses = input.nextInt();

                for (int i = 1; i <= numberOfProcesses; i++) {
                    System.out.println("\nProcess P" + i);

                    System.out.print("Arrival Time: ");
                    int arrivalTime = input.nextInt();

                    System.out.print("Burst Time: ");
                    int burstTime = input.nextInt();

                    System.out.print("Priority: ");
                    int priority = input.nextInt();

                    processes.add(new Process(i, arrivalTime, burstTime, priority));
                }

                System.out.print("\nTime Quantum: ");
                quantum = input.nextInt();

                System.out.print("Context Switch Time: ");
                cs = input.nextInt();
                break;

            default:
                System.out.println("Invalid option.");
                input.close();
                return;
        }

        if (choice == 1 || choice == 2) {
            System.out.println("\nDefault Parameters: Q = " + quantum + ", CS = " + cs);
            System.out.println("1. default");
            System.out.println("2. Change q and cs");
            System.out.print("Choose an option: ");

            int parameterChoice = input.nextInt();

            if (parameterChoice == 2) {
                System.out.print("q: ");
                quantum = input.nextInt();

                System.out.print("cs: ");
                cs = input.nextInt();
            }
        }
        System.out.println("================================================");
        System.out.println("                      Process       ");
        System.out.printf("%-10s %-12s %-12s %-10s%n",
                "Process", "Arrival", "Burst", "Priority");

        for (Process p : processes) {
            System.out.printf("%-10s %-12d %-12d %-10d%n",
                    "P" + p.getPid(), p.getArrivalTime(),
                    p.getBurstTime(), p.getPriority());
        }

        System.out.println("\nQuantum: " + quantum);
        System.out.println("Context Switch: " + cs);

        System.out.println("\n          Algorithm         ");
        System.out.println("1. SJF");
        System.out.println("2. ACS");
        System.out.println("3. Both");
        System.out.print("Choose an algorithm: ");

        int algorithmChoice = input.nextInt();

        if (algorithmChoice == 1 || algorithmChoice == 3) {
            System.out.println("================================================");
            System.out.println("                    SJF results        ");
            SJF sjf = new SJF();
            Result sjfResult = sjf.run(processes, cs);
            sjfResult.printGanttChart();
            Metrics.printResults(sjfResult.getProcesses());
        }

        if (algorithmChoice == 2 || algorithmChoice == 3) {
            System.out.println("================================================");
            System.out.println("\n                   ACS Results        ");
            ACS acs = new ACS(quantum, cs);
            Result acsResult = acs.run(processes);
            acsResult.printGanttChart();
            Metrics.printResults(acsResult.getProcesses());
            acsResult.printQueueHistory();
        }

        if (algorithmChoice < 1 || algorithmChoice > 3) {
            System.out.println("Invalid algorithm choice.");
        }

        input.close();
    }
}
