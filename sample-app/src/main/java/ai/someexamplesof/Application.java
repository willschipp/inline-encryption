package ai.someexamplesof;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

import ai.someexamplesof.service.Orchestrator;

@SpringBootApplication
public class Application implements CommandLineRunner {

    public static void main(String... args) throws Exception {
        SpringApplication.run(Application.class,args);
    }

    @Autowired
    Orchestrator orchestrator;

    @Override
    public void run(String... args) throws Exception {
        //execute
        orchestrator.execute();
    }
    
}
