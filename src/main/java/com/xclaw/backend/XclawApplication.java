package com.xclaw.backend;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * XClaw Backend Application
 * OpenClaw Web Interface Platform
 */
@SpringBootApplication
@MapperScan("com.xclaw.backend.mapper")
public class XclawApplication {

    public static void main(String[] args) {
        SpringApplication.run(XclawApplication.class, args);
        System.out.println("============================================");
        System.out.println("  XClaw Backend Started Successfully!");
        System.out.println("  Port: 8003");
        System.out.println("  H2 Console: http://localhost:8003/h2-console");
        System.out.println("============================================");
    }
}
