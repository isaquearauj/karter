package br.com.karter;

import org.springframework.boot.SpringApplication;

public class TestKarterApiApplication {

    public static void main(String[] args) {
        SpringApplication.from(KarterApiApplication::main).with(TestcontainersConfiguration.class).run(args);
    }

}
