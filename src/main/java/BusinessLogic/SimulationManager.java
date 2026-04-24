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
    public int timeLimit;
    public int minArrivalTime;
    public int maxArrivalTime;
    public int minServiceTime;
    public int maxServiceTime;
    public int numberOfServers;
    public int numberOfClients;
    public SelectionPolicy selectionPolicy;

    private Scheduler scheduler;
    private SimulationFrame frame;
    private List<Task> generatedTasks;

    public SimulationManager(SimulationFrame frame) {
        this.frame = frame;
    }

    private void initFromFrame() {
        numberOfClients = frame.getNumClients();
        numberOfServers = frame.getNumQueues();
        timeLimit = frame.getTimeLimit();
        minArrivalTime = frame.getMinArrival();
        maxArrivalTime = frame.getMaxArrival();
        minServiceTime = frame.getMinService();
        maxServiceTime = frame.getMaxService();
        selectionPolicy = frame.isShortestTime() ? SelectionPolicy.SHORTEST_TIME : SelectionPolicy.SHORTEST_QUEUE;
    }

    private void generateNRandomTasks() {
        Random random = new Random();
        generatedTasks = new ArrayList<>();
        for (int i = 1; i <= numberOfClients; i++) {
            int arrival = minArrivalTime + random.nextInt(maxArrivalTime - minArrivalTime + 1);
            int service = minServiceTime + random.nextInt(maxServiceTime - minServiceTime + 1);
            generatedTasks.add(new Task(i, arrival, service));
        }
        Collections.sort(generatedTasks);
    }


    @Override
    public void run() {
        initFromFrame(); //citim valorie din GUI
        generateNRandomTasks();

        scheduler = new Scheduler(numberOfServers, numberOfClients); //se creeaza si pornesc therad-urile din server
        scheduler.changeStrategy(selectionPolicy);
        frame.initQueues(numberOfServers);

        try { Thread.sleep(200); } catch (InterruptedException ignored) {}

        PrintWriter log = openLogFile("simulation_log.txt");

        int currentTime = 0;
        int peakHour = 0;
        int peakClients = 0;
        double totalServiceTime = 0;
        int totalClientsDispatched = 0;

        while (currentTime <= timeLimit) {

            //dam drumul la task-uri
            Iterator<Task> it = generatedTasks.iterator();
            while (it.hasNext()) {
                Task t = it.next();
                if (t.getArrivalTime() <= currentTime) {
                    t.setWaitingTime(currentTime - t.getArrivalTime());
                    totalServiceTime += t.getServiceTime();
                    totalClientsDispatched++;
                    scheduler.dispatchTask(t);
                    it.remove();
                }
            }

            //peak hour (numaram cati clienti sunt total in toate cozile)
            int inQueues = clientsInQueues();
            if (inQueues > peakClients) {
                peakClients = inQueues;
                peakHour = currentTime;
            }

            //scriem in fisierul log
            String entry = buildLogEntry(currentTime);
            frame.updateTime(currentTime);
            updateGuiQueues();
            updateGuiWaiting();
            frame.appendLog(entry);
            writeToLog(log, entry);

            //oprim
            if (generatedTasks.isEmpty() && allQueuesEmpty()) break;

            currentTime++;
            try {
                Thread.sleep(1000);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            }
        }

        double avgWaiting = scheduler.getAverageWaitingTime();
        double avgService = totalClientsDispatched > 0
                ? totalServiceTime / totalClientsDispatched : 0;

        String results = String.format(
                "Average waiting time: %.2f%nAverage service time: %.2f%nPeak hour: %d%n",
                avgWaiting, avgService, peakHour);

        frame.appendLog(results);
        frame.showResults(avgWaiting, avgService, peakHour);
        writeToLog(log, results);
        closeLog(log);

        for (Server s : scheduler.getServers()) s.stop();
    }

    private double computeAvgWaiting() {
        return scheduler.getAverageWaitingTime();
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
            if (s.getWaitingPeriod() > 0) return false;
        }
        return true;
    }

    private int clientsInQueues() {
        int count = 0;
        for (Server s : scheduler.getServers()) count += s.getQueueSize();
        return count;
    }

    private int clientsInSystem() {
        return generatedTasks.size() + clientsInQueues();
    }

    private PrintWriter openLogFile(String filename) {
        try {
            return new PrintWriter(new FileWriter(filename));
        } catch (IOException e) {
            System.err.println("Could not open log file " + filename + ": " + e.getMessage());
            return null;
        }
    }

    private void writeToLog(PrintWriter pw, String text) {
        if (pw != null) pw.print(text);
    }

    private void closeLog(PrintWriter pw) {
        if (pw != null) pw.close();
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

