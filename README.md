# Cloud-Cluster CPU Scheduling Simulator

A Java simulator (console version plus a JavaFX GUI) for CS241 (Operating Systems 1), Faculty of Computers and Artificial Intelligence, Cairo University, Assignment 2. It models a node that runs mixed container workloads (CPU-heavy batch jobs and latency-sensitive interactive jobs) and compares two schedulers with context-switch (CS) cost included.

## Schedulers

1. **Preemptive Shortest-Job First (SJF / SRTF).** The process with the shortest remaining time always runs. A context switch is charged whenever the CPU changes from one process to a different one.
2. **Adaptive Container Scheduler (ACS)**, three tiers:
   - **Tier 1, Round Robin.** Every new process starts here with a fixed time quantum, so interactive jobs get quick responses.
   - **Tier 2, non-preemptive priority.** A process that uses its whole quantum without finishing is treated as a batch job and moved here. Once it starts running it cannot be preempted. A lower number means a higher priority.
   - **Tier 3, aging.** Waiting in Tier 2 raises priority: effective priority = initial priority - floor(waiting time / 4). This reduces the risk of starvation for low-priority processes, since their priority improves the longer they wait.

## Output

- Gantt chart (process runs and context switches)
- Per process: completion, turnaround (TAT), waiting (WT) and response (RT) time
- Average waiting time and average turnaround time
- ACS queue history: contents of Tier 1 and Tier 2 (remaining time and effective priority). ACS records a snapshot at every time unit.

## Project structure

```
pom.xml                  Maven build (JavaFX, main class MainApp)
src/
  Main.java              console menu and input
  Process.java           process data and state
  SJF.java               preemptive SJF
  ACS.java               ACS with Tier1, Tier2 and Tier3 classes
  Result.java            Gantt chart and queue history
  Metrics.java           WT / TAT / RT calculation and printing
  gui/
    MainApp.java         JavaFX application (Setup, Simulation and Results pages)
    Engine.java          runs SJF / ACS and prepares the data for the GUI
    LiveBoard.java       live view of the CPU, Tier 1 / Tier 2 queues and event log
    GanttView.java       animated Gantt chart
    ResultsPage.java     SJF vs ACS comparison and per-process tables
    Theme.java           colours and animation helpers
  main/resources/
    style.css            GUI stylesheet
```

The scheduling classes are shared by the console version and the GUI.

## Build and run

### Console version

Requires JDK 11 or newer.

```bash
javac -d out src/*.java
java -cp out Main
```

Or open the folder in IntelliJ IDEA and run `Main` with the normal Run button.

### GUI version

Requires the JDK and Maven versions set in `pom.xml` (Java 27, JavaFX 27.0.1). In IntelliJ IDEA open the Maven tool window and run `Plugins > javafx > javafx:run`, or from a terminal:

```bash
mvn javafx:run
```

This starts `MainApp`.

The GUI has three pages:

1. **Setup:** choose Test Case 1, Test Case 2 or custom input (add or remove processes, set the quantum and the context-switch time), pick SJF, ACS or both, then press Run Simulation.
2. **Simulation:** live view that plays the run. Controls: Play/Pause, Restart, Skip to end, a timeline slider to jump to any time, and a speed slider. Switch between the SJF and ACS views.
3. **Results:** SJF vs ACS averages (waiting, turnaround, response, CPU utilization, context switches) and per-process tables.

## Console usage

1. Choose a test case: `1` (Test Case 1), `2` (Test Case 2) or `3` (enter your own processes, quantum and context-switch time).
2. Choose an algorithm: `1` SJF, `2` ACS or `3` both.

### Built-in test cases

| Test | Processes (arrival, burst, priority) | Quantum | CS |
|------|---------------------------------------|---------|----|
| 1 | P1 (0, 4, 2), P2 (1, 7, 3), P3 (3, 2, 1) | 3 | 0 |
| 2 | P1 (0, 5, 4), P2 (1, 6, 2), P3 (4, 4, 3) | 3 | 1 |

### Verified ACS results

| Test | Finish times (P1, P2, P3) | Avg turnaround | Avg waiting |
|------|---------------------------|----------------|-------------|
| 1 | 9, 13, 8 | 8.67 | 4.33 |
| 2 | 18, 15, 20 | 16.00 | 11.00 |

These match the assignment's expected tables.

## Course context

Coursework for CS241 Operating Systems 1, Faculty of Computers and Artificial Intelligence, Cairo University.

