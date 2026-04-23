package Model;

public class Task implements Comparable<Task> {
    private int ID;
    private int arrivalTime;
    private volatile int serviceTime;
    private int waitingTime;


    public Task(int ID, int arrivalTime, int serviceTime) {
        this.ID = ID;
        this.arrivalTime = arrivalTime;
        this.serviceTime = serviceTime;
        this.waitingTime = 0;
    }

    public void decrementServiceTime(){
        this.serviceTime--;
    }

    @Override
    public String toString() {
        return "(" + ID +
                ", " + arrivalTime +
                ", " + serviceTime +
                ')';
    }

    public int getID() { return ID;}
    public void setID(int ID) { this.ID = ID;}
    public int getArrivalTime() { return arrivalTime;}
    public void setArrivalTime(int arrivalTime) {this.arrivalTime = arrivalTime;}
    public int getServiceTime() {return serviceTime;}
    public void setServiceTime(int serviceTime) { this.serviceTime = serviceTime;}
    public int getWaitingTime() { return waitingTime;}
    public void setWaitingTime(int waitingTime) {this.waitingTime = waitingTime;}

    @Override
    public int compareTo(Task o) {
        return Integer.compare(this.arrivalTime, o.arrivalTime);
    }
}
