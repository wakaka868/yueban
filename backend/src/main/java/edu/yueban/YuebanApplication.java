package edu.yueban;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
@MapperScan("edu.yueban.mapper")
public class YuebanApplication {
    public static void main(String[] args) {
        SpringApplication.run(YuebanApplication.class, args);
    }
}
