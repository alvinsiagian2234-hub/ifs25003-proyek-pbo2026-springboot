package org.delcom.ifs25003springbootdefectwise;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class App {
    public static void main(String[] args) {
        DotEnv.loadDefault();
        SpringApplication.run(App.class, args);
    }
}
