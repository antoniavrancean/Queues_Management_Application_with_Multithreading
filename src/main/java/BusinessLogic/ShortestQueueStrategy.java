package BusinessLogic;

import Model.Server;
import Model.Task;

import java.util.List;

public class ShortestQueueStrategy implements Strategy{
    @Override
    public void addTask(List<Server> servers, Task t) {
        Server min = servers.get(0);
        for(Server s : servers){
            if(s.getQueueSize() < min.getQueueSize()){
                min = s;
            }
        }
        t.setWaitingTime(min.getWaitingPeriod());
        min.addTask(t);
    }
}
