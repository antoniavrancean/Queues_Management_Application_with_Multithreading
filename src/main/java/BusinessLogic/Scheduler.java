package BusinessLogic;

import Model.Server;
import Model.Task;

import java.util.ArrayList;
import java.util.List;

public class Scheduler {
    private List<Server> servers;
    private int maxNoServers;
    private int maxTasksPerServer;
    private Strategy strategy;

    private double totalWaitingTime = 0;
    private int totalDispatched = 0;

    public Scheduler(int maxNoServers, int maxTasksPerServer) {
        this.maxNoServers = maxNoServers;
        this.maxTasksPerServer = maxTasksPerServer;
        servers = new ArrayList<>();

        for(int i = 0; i < maxNoServers; i++){
            Server s = new Server();
            Thread t = new Thread(s);
            t.setDaemon(true);
            t.start();
            servers.add(s);
        }
    }

    public void changeStrategy(SelectionPolicy policy){
        if(policy == SelectionPolicy.SHORTEST_QUEUE){
            strategy = new ShortestQueueStrategy();
        }
        if(policy == SelectionPolicy.SHORTEST_TIME){
            strategy = new ShortestTimeStrategy();
        }
    }

    public void dispatchTask(Task t){
        strategy.addTask(servers, t);
        totalWaitingTime += t.getWaitingTime();
        totalDispatched++;
    }

    public double getAverageWaitingTime(){
        return totalDispatched > 0 ? totalWaitingTime / totalDispatched : 0;
    }

    public List<Server> getServers(){return servers;}
}
