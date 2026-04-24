package Model;

import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.atomic.AtomicInteger;

public class Server implements Runnable {
    private BlockingQueue<Task> tasks;
    private AtomicInteger waitingPeriod;
    private volatile boolean running = true;

    public Server( ) {
        this.tasks = new LinkedBlockingQueue<Task>();
        this.waitingPeriod = new AtomicInteger(0);
    }

    public void addTask(Task newTask){
        tasks.add(newTask);
        waitingPeriod.addAndGet(newTask.getServiceTime());
    }

    @Override
    public void run() {
        while (running) {
            Task current = tasks.peek();//ne uitam la primul task
            if (current != null) {
                try {
                    Thread.sleep(1000); //asteptam o secunda
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    return;
                }
                current.decrementServiceTime();
                waitingPeriod.decrementAndGet();
                if (current.getServiceTime() <= 0) {
                    tasks.poll();   //scoatem task ul terminal din coada
                }
            } else {
                try {
                    Thread.sleep(100); //daca coada e goala,mai asteptam putin
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    return;
                }
            }
        }
    }

    public void stop() {
        running = false;
    }

    //pt ShorthestQueueStrategy
    public int getQueueSize() {
        return tasks.size();
    }
    public Task[] getTasks() {return tasks.toArray(new Task[0]);}
    public void setTasks(BlockingQueue<Task> tasks) {this.tasks = tasks;}
    public int getWaitingPeriod() {return waitingPeriod.get();}
    public void setWaitingPeriod(AtomicInteger waitingPeriod) {this.waitingPeriod = waitingPeriod;}
}
