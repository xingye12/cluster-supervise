package com.example.supervise.socketserver;

import com.example.supervise.socketserver.net.NettyServer;
import com.example.supervise.socketserver.controller.CheckClientController;
import com.example.supervise.socketserver.controller.CheckServerController;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.ComponentScan;

@SpringBootApplication
@ComponentScan(basePackages = "com.example.supervise")
public class SocketServerApplication {
    public static void main(String[] args) throws Exception {
        Class<?>[] classes = new Class<?>[4];
        classes[0] = SocketServerApplication.class;
        classes[1] = CheckClientController.class;
        classes[2] = CheckServerController.class;
        classes[3] = NettyServer.class;

        SpringApplication.run(classes, args);
    }
}

