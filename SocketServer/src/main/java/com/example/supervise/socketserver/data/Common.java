

package com.example.supervise.socketserver.data;

import java.util.concurrent.atomic.AtomicLong;


public class Common {
    
    public static final AtomicLong SERVER_ID = new AtomicLong(0);
    
    public static final Clients CLIENTS = new Clients();
    public static final Servers SERVERS = new Servers();
}
