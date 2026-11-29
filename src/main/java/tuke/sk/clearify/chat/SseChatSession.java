package tuke.sk.clearify.chat;
import java.io.InputStream;
import java.io.IOException;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
import tools.jackson.databind.json.JsonMapper;
final class SseChatSession implements ModelGateway.Output {
 final SseEmitter emitter;
 private final AtomicBoolean finished=new AtomicBoolean();
 private final AtomicReference<InputStream> body=new AtomicReference<>();
 private final JsonMapper json=JsonMapper.builder().build();
 private volatile Thread worker;
 SseChatSession(long timeoutMillis){emitter=new SseEmitter(timeoutMillis);
  emitter.onCompletion(this::cancel);emitter.onError(error->cancel());emitter.onTimeout(this::cancel);}
 void worker(Thread value){worker=value;if(finished.get())value.interrupt();}
 public boolean active(){return !finished.get();}
 public void attach(InputStream value){body.set(value);if(finished.get())closeBody();}
 public void text(String value)throws IOException{send("delta",Map.of("text",value));}
 synchronized void send(String event,Object value)throws IOException{if(active())emitter.send(SseEmitter.event().name(event).data(json.writeValueAsString(value)));}
 synchronized void done(ModelGateway.Timing timing)throws IOException{if(finished.compareAndSet(false,true)){
  emitter.send(SseEmitter.event().name("done").data(json.writeValueAsString(Map.of("firstTokenMs",timing.firstTokenMs(),"totalMs",timing.totalMs()))));emitter.complete();}}
 synchronized void error(String code,String message){if(finished.compareAndSet(false,true)){
  try{emitter.send(SseEmitter.event().name("error").data(json.writeValueAsString(Map.of("code",code,"message",message))));}catch(Exception ignored){}
  emitter.complete();}}
 void cancel(){finished.set(true);closeBody();Thread running=worker;if(running!=null&&running!=Thread.currentThread())running.interrupt();}
 void closeBody(){var value=body.getAndSet(null);if(value!=null)try{value.close();}catch(IOException ignored){}}
}
