package com.xie.opencode.sample;


import com.xie.opencode.core.annotation.EnableOpenCode;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
@EnableOpenCode
public class OpenCodeChatApplication {

    public static void main(String[] args) {
        SpringApplication.run(OpenCodeChatApplication.class, args);
    }
}
