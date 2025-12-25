
package com.example.supervise.socketserver.data;

import com.example.supervise.common.data.Data;
import com.example.supervise.common.data.Server;

import java.util.concurrent.ConcurrentHashMap;


public class Servers extends Data {
    private volatile ConcurrentHashMap<String, Server> servers = new ConcurrentHashMap<String, Server>();
    
    /**
     * Getter for property 'servers'.
     *
     * @return Value for property 'servers'.
     */
    public ConcurrentHashMap<String, Server> getServers() {
        return servers;
    }
    
    /**
     * Setter for property 'servers'.
     *
     * @param servers Value to set for property 'servers'.
     */
    public void setServers(
            ConcurrentHashMap<String, Server> servers)
    {
        this.servers = servers;
    }
    
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        
        Servers servers1 = (Servers) o;
        
        return servers != null ? servers.equals(servers1.servers) : servers1.servers == null;
    }
    
    @Override
    public int hashCode() {
        return servers != null ? servers.hashCode() : 0;
    }
}
