import java.util.List;

public class Metrics {

    public static int calculateTAT(Process p) {
        return p.getCompletionTime() - p.getArrivalTime();
    }

    public static int calculateWT(Process p) {
        return calculateTAT(p) - p.getBurstTime();
    }

    public static int calculateRT(Process p) {
        return p.getFirstStartTime() - p.getArrivalTime();
    }

    public static void printResults(List<Process> processes) {

        if (processes == null || processes.isEmpty()) {
            System.out.println("No processes to display.");
            return;
        }

        double totalWT = 0;
        double totalTAT = 0;

        System.out.println("\n============== Scheduling Results ==============");

        System.out.printf("%-10s %-8s %-8s %-8s %-8s %-8s%n",
                "Process", "AT", "CT", "TAT", "WT", "RT");

        for (Process p : processes) {

            int at = p.getArrivalTime();
            int ct = p.getCompletionTime();
            int tat = calculateTAT(p);
            int wt = calculateWT(p);
            int rt = calculateRT(p);

            totalWT += wt;
            totalTAT += tat;

            System.out.printf("%-10s %-8d %-8d %-8d %-8d %-8d%n",
                    "P" + p.getPid(), at, ct, tat, wt, rt);
        }

        double averageWT = totalWT / processes.size();
        double averageTAT = totalTAT / processes.size();

        System.out.println("------------------------------------------------");

        System.out.printf("Average Waiting Time: %.2f%n", averageWT);
        System.out.printf("Average Turnaround Time: %.2f%n", averageTAT);

        System.out.println("================================================");
    }
}