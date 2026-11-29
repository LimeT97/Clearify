package tuke.sk.clearify.chat;
import java.net.http.HttpClient;
import java.time.Clock;
import java.time.Duration;
import java.util.concurrent.*;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
@Configuration
class ChatInfrastructure {
 @Bean(destroyMethod="shutdownNow") HttpClient modelHttpClient(){return HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();}
 @Bean(destroyMethod="shutdownNow") ExecutorService chatWorkers(){return Executors.newVirtualThreadPerTaskExecutor();}
 @Bean(destroyMethod="shutdownNow") ScheduledExecutorService chatTimer(){return Executors.newSingleThreadScheduledExecutor();}
 @Bean Semaphore chatCapacity(){return new Semaphore(4);}
 @Bean Clock chatClock(){return Clock.systemUTC();}
}
