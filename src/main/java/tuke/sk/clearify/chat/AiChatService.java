package tuke.sk.clearify.chat;
import java.util.Map;
import java.util.concurrent.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
@Service
@EnableConfigurationProperties(AiSettings.class)
public class AiChatService {
 private static final Logger log=LoggerFactory.getLogger(AiChatService.class);
 private final AiSettings settings;private final ChatPreparation preparation;private final ModelGateway model;
 private final ExecutorService workers;private final ScheduledExecutorService timer;private final Semaphore capacity;
 public AiChatService(AiSettings settings,ChatPreparation preparation,ModelGateway model,
  @Qualifier("chatWorkers") ExecutorService workers,ScheduledExecutorService timer,Semaphore capacity){
  this.settings=settings;this.preparation=preparation;this.model=model;this.workers=workers;this.timer=timer;this.capacity=capacity;}
 public SseEmitter stream(ChatRequest request){
  if(!settings.configured())throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,"AI is not configured");
  if(!capacity.tryAcquire())throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS,"AI is busy");
  var session=new SseChatSession((settings.boundedTimeoutSeconds()+2)*1000);
  try{workers.submit(()->run(request,session));}catch(RejectedExecutionException failure){capacity.release();throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE);}
  return session.emitter;
 }
 private void run(ChatRequest request,SseChatSession session){
  session.worker(Thread.currentThread());
  var deadline=timer.schedule(()->{session.error("timeout","Odpoveď trvala príliš dlho. Skús správu poslať znova.");session.cancel();},settings.boundedTimeoutSeconds(),TimeUnit.SECONDS);
  try{
   session.send("status",Map.of("message","Pripravujem odpoveď…"));
   var prepared=preparation.prepare(request);
   if(!session.active())return;
   var timing=model.stream(prepared,session);
   session.done(timing);
   log.info("AI stream firstTokenMs={} totalMs={}",timing.firstTokenMs(),timing.totalMs());
  }catch(ModelGateway.Failure failure){session.error(failure.code,failure.getMessage());}
  catch(Exception failure){session.error("connection_error","Nepodarilo sa spojiť s modelom. Skús to znova.");log.warn("AI stream failed type={}",failure.getClass().getSimpleName());}
  finally{deadline.cancel(false);session.closeBody();capacity.release();}
 }
}
