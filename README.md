# Cloud-Cluster CPU Scheduling Simulator

A Java console simulator for CS241 (Operating Systems 1), Faculty of Computers and Artificial Intelligence, Cairo University, Assignment 2. It models a node that runs mixed container workloads (CPU-heavy batch jobs and latency-sensitive interactive jobs) and compares two schedulers with context-switch (CS) cost included.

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
- ACS queue history: contents of Tier 1 and Tier 2 (remaining time and effective priority). Snapshots are printed at scheduling decisions (when a process is about to be picked), not at every single time unit.

## Project structure

```
src/
  Main.java      menu and input
  Process.java   process data and state
  SJF.java       preemptive SJF
  ACS.java       ACS with Tier1, Tier2 and Tier3 classes
  Result.java    Gantt chart and queue history
  Metrics.java   WT / TAT / RT calculation and printing
```

## Build and run

Requires JDK 11 or newer.

```bash
javac -d out src/*.java
java -cp out Main
```

Or open the folder in IntelliJ IDEA and run `Main`.

## Usage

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
