package BusinessLogic;

import GUI.SimulationFrame;
import Model.Server;
import Model.Task;

import javax.swing.*;
import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.*;

public class SimulationManager implements Runnable{
    //teoretic le citim din interfata, acum de test
    public int timeLimit = 60;
    public int minArrivalTime = 2;
    public int maxArrivalTime = 30;
    public int minServiceTime = 2;
    public int maxServiceTime = 4;
    public int numberOfServers = 2;
    public int numberOfClients = 4;
    public SelectionPolicy selectionPolicy = SelectionPolicy.SHORTEST_TIME;

    private Scheduler scheduler;
    private SimulationFrame frame;
    private List<Task> generatedTasks;

    //statistice
    private double totalWaitingTime = 0;
    private int totalClientsServed = 0;

    public SimulationManager(SimulationFrame frame) {
        this.frame = frame;
    }

/*    public SimulationManager() {
        scheduler = new Scheduler(numberOfServers, numberOfClients);
        scheduler.changeStrategy(selectionPolicy);
        generatedTasks = new ArrayList<>();
        generateNRandomTasks();
    }
*/

    private void initFromFrame() {
        numberOfClients = frame.getNumClients();
        numberOfServers = frame.getNumQueues();
        timeLimit       = frame.getTimeLimit();
        minArrivalTime  = frame.getMinArrival();
        maxArrivalTime  = frame.getMaxArrival();
        minServiceTime  = frame.getMinService();
        maxServiceTime  = frame.getMaxService();
        selectionPolicy = frame.isShortestTime()
                ? SelectionPolicy.SHORTEST_TIME
                : SelectionPolicy.SHORTEST_QUEUE;
    }

    private void generateNRandomTasks(){
        Random random = new Random();
        for(int i = 1; i <= numberOfClients; i++){
            int arrival = minArrivalTime + random.nextInt(maxArrivalTime - minArrivalTime + 1);
            int service = minServiceTime + random.nextInt(maxServiceTime - minServiceTime + 1);
            generatedTasks.add(new Task(i, arrival, service));
        }
        Collections.sort(generatedTasks);
    }

    @Override
    public void run(){
        initFromFrame();
        generateNRandomTasks();

        scheduler = new Scheduler(numberOfServers, numberOfClients);
        scheduler.changeStrategy(selectionPolicy);

        //zicem GUI cate cozi sa creeze
        frame.initQueues(numberOfServers);

        //mica intarziere ca sa creem panourile
        try {
            Thread.sleep(200);
        } catch (InterruptedException ignored) {}

        PrintWriter log = openLogFile();

        int currentTime = 0;
        totalWaitingTime = 0;
        totalClientsServed = 0;
        int peakHour = 0;
        int peakClients = 0;

        //sa stim cand intra fiecare task in queue (ca sa putem calcula waiting time)
        Map<Integer, Integer> dispatchTime = new HashMap<>();

        while (currentTime < timeLimit) {
            //eliberam clientii care au arrival time <= current time
            Iterator<Task> it = generatedTasks.iterator();
            while (it.hasNext()) {
                Task t = it.next();
                if (t.getArrivalTime() <= currentTime) {
                    dispatchTime.put(t.getID(), currentTime);
                    totalWaitingTime += (currentTime - t.getArrivalTime());
                    totalClientsServed++;
                    scheduler.dispatchTask(t);
                    it.remove();
                }
            }

            //pt a vedea peak hour
            int inSystem = clientsInSystem();
            if (inSystem > peakClients) {
                peakClients = inSystem;
                peakHour = currentTime;
            }


            String entry = buildLogEntry(currentTime);
            frame.updateTime(currentTime);
            updateGuiQueues();
            updateGuiWaiting();
            frame.appendLog(entry);
            if (log != null) log.print(entry);

            if (generatedTasks.isEmpty() && allQueuesEmpty()) break;

            currentTime++;
            try {
                Thread.sleep(1000);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            }
        }

        //construim statisticile
        double avgWaiting = totalClientsServed > 0
                ? totalWaitingTime / totalClientsServed : 0;
        double avgService = (minServiceTime + maxServiceTime) / 2.0;

        String results = String.format(
                "Average waiting time: %.2f%nAverage service time: %.2f%nPeak hour: %d%n",
                avgWaiting, avgService, peakHour);
        frame.appendLog(results);
        frame.showResults(avgWaiting, avgService, peakHour);

        if (log != null) {
            log.print(results);
            log.close();
        }
    }
    private String buildLogEntry(int currentTime) {
        StringBuilder sb = new StringBuilder();
        sb.append("Time ").append(currentTime).append("\n");

        sb.append("Waiting clients: ");
        if (generatedTasks.isEmpty()) {
            sb.append("none");
        } else {
            for (Task t : generatedTasks) sb.append(t).append(", ");
        }
        sb.append("\n");

        List<Server> servers = scheduler.getServers();
        for (int i = 0; i < servers.size(); i++) {
            sb.append("Queue ").append(i + 1).append(": ");
            Task[] tasks = servers.get(i).getTasks();
            if (tasks.length == 0) {
                sb.append("closed");
            } else {
                for (Task t : tasks)
                    sb.append(t).append(" ");
            }
            sb.append("\n");
        }
        sb.append("\n");
        return sb.toString();
    }

    private void updateGuiQueues() {
        List<Server> servers = scheduler.getServers();
        for (int i = 0; i < servers.size(); i++) {
            Task[] tasks = servers.get(i).getTasks();
            if (tasks.length == 0) {
                frame.updateQueue(i, "closed");
            } else {
                StringBuilder sb = new StringBuilder();
                for (Task t : tasks) sb.append(t).append("  ");
                frame.updateQueue(i, sb.toString().trim());
            }
        }
    }

    private void updateGuiWaiting() {
        if (generatedTasks.isEmpty()) {
            frame.updateWaiting("none");
        } else {
            StringBuilder sb = new StringBuilder();
            for (Task t : generatedTasks) sb.append(t).append("  ");
            frame.updateWaiting(sb.toString().trim());
        }
    }

    private boolean allQueuesEmpty() {
        for (Server s : scheduler.getServers()) {
            if (s.getQueueSize() > 0) return false;
        }
        return true;
    }

    private int clientsInSystem() {
        int count = generatedTasks.size();
        for (Server s : scheduler.getServers()) count += s.getQueueSize();
        return count;
    }

    private PrintWriter openLogFile() {
        try {
            return new PrintWriter(new FileWriter("simulation_log.txt"));
        } catch (IOException e) {
            System.err.println("Could not open log file: " + e.getMessage());
            return null;
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            SimulationFrame frame = new SimulationFrame();
            SimulationManager manager = new SimulationManager(frame);
            frame.setOnStart(manager);
            frame.setVisible(true);
        });
    }
}

