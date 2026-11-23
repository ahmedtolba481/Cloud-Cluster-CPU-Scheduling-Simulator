public class Process {

    private int pid;
    private int arrivalTime;
    private int burstTime;
    private int priority;
    private int remainingTime;
    private int effectivePriority;
    private int firstStartTime;
    private int completionTime;
    private int tier;
    private int tier2EntryTime;

    public Process(int pid, int arrivalTime, int burstTime, int priority) {
        this.pid = pid;
        this.arrivalTime = arrivalTime;
        this.burstTime = burstTime;
        this.priority = priority;
        this.remainingTime = burstTime;
        this.effectivePriority = priority;
        this.firstStartTime = -1;
        this.completionTime = -1;
        this.tier = 1;
        this.tier2EntryTime = -1;
    }
    public int getPid() {
        return pid;
    }
    public int getArrivalTime() {
        return arrivalTime;
    }
    public int getBurstTime() {
        return burstTime;
    }
    public int getPriority() {
        return priority;
    }
    public int getRemainingTime() {
        return remainingTime;
    }
    public int getEffectivePriority() {
        return effectivePriority;
    }
    public int getFirstStartTime() {
        return firstStartTime;
    }
    public int getCompletionTime() {
        return completionTime;
    }
    public int getTier() {
        return tier;
    }
    public int getTier2EntryTime() {
        return tier2EntryTime;
    }
    public void setRemainingTime(int remainingTime) {
        this.remainingTime = remainingTime;
    }
    public void setEffectivePriority(int effectivePriority) {
        this.effectivePriority = effectivePriority;
    }
    public void setFirstStartTime(int firstStartTime) {
        if (this.firstStartTime == -1) {
            this.firstStartTime = firstStartTime;
        }
    }
    public void setCompletionTime(int completionTime) {
        this.completionTime = completionTime;
    }
    public void setTier(int tier) {
        this.tier = tier;
    }
    public void setTier2EntryTime(int tier2EntryTime) {
        this.tier2EntryTime = tier2EntryTime;
    }
}