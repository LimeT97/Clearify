package tuke.sk.clearify.chat;
import java.io.*;
import java.net.URI;
import java.net.http.*;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;
@Component
public class OpenAiModelGateway implements ModelGateway {
 private final AiSettings settings;
 private final HttpClient client;
 private final JsonMapper json=JsonMapper.builder().build();
 public OpenAiModelGateway(AiSettings settings,HttpClient client){this.settings=settings;this.client=client;}
 public Timing stream(List<Map<String,String>> messages,Output output) throws Exception {
  long start=System.nanoTime(),first=-1;
  String payload=json.writeValueAsString(Map.of("model",settings.model(),"messages",messages,"stream",true,"max_tokens",settings.boundedMaxTokens()));
  URI uri=URI.create(settings.baseUrl().replaceAll("/+$","")+"/chat/completions");
  if(!"https".equals(uri.getScheme())&&!("http".equals(uri.getScheme())&&("localhost".equals(uri.getHost())||"127.0.0.1".equals(uri.getHost()))))throw new IOException("Invalid provider URL");
  var request=HttpRequest.newBuilder(uri).timeout(Duration.ofSeconds(settings.boundedTimeoutSeconds()))
   .header("Authorization","Bearer "+settings.apiKey()).header("Content-Type","application/json").header("Accept","text/event-stream")
   .POST(HttpRequest.BodyPublishers.ofString(payload)).build();
  var response=client.send(request,HttpResponse.BodyHandlers.ofInputStream());
  output.attach(response.body());
  try(var body=response.body()) {
   if(!output.active())throw new IOException("Cancelled");
   if(response.statusCode()!=200)throw new Failure(response.statusCode()==429?"rate_limit":"provider_error",
    response.statusCode()==429?"Model je vyťažený. Skús to o chvíľu.":"Model momentálne neodpovedá. Skontroluj konfiguráciu API na backende.");
   var reader=new BufferedReader(new InputStreamReader(body,StandardCharsets.UTF_8));
   var event=new StringBuilder();boolean done=false,contentSeen=false;int contentSize=0;String finish="",line;
   while(output.active()&&(line=readLine(reader))!=null){
    if(!line.isEmpty()){
     if(line.startsWith("data:")){String data=line.substring(5);if(data.startsWith(" "))data=data.substring(1);
      if(!event.isEmpty())event.append('\n');event.append(data);if(event.length()>65536)throw new IOException("Oversized provider event");}
     continue;
    }
    if(event.isEmpty())continue;
    String data=event.toString();event.setLength(0);
    if("[DONE]".equals(data)){done=true;break;}
    var chunk=json.readTree(data);if(chunk.has("error"))throw new IOException("Provider stream error");
    var choices=chunk.path("choices");if(!choices.isArray()||choices.isEmpty())continue;
    var choice=choices.get(0);var text=choice.path("delta").path("content");
    if(text.isString()&&!text.asString().isEmpty()){
     if(first<0)first=elapsed(start);String value=text.asString();contentSize+=value.length();
     if(contentSize>32000)throw new IOException("Oversized answer");output.text(value);contentSeen=true;
    }
    var reason=choice.path("finish_reason");if(reason.isString())finish=reason.asString();
   }
   if(!contentSeen||(!done&&finish.isEmpty()))throw new IOException("Incomplete provider stream");
   if(!"stop".equals(finish))throw new Failure("incomplete","Odpoveď bola prerušená. Skús otázku spresniť alebo poslať znova.");
   return new Timing(first,elapsed(start));
  }
 }
 private static long elapsed(long start){return TimeUnit.NANOSECONDS.toMillis(System.nanoTime()-start);}
 private static String readLine(BufferedReader reader)throws IOException{
  var line=new StringBuilder();int c;while((c=reader.read())!=-1){if(c=='\n')return line.toString();if(c!='\r')line.append((char)c);
   if(line.length()>65536)throw new IOException("Oversized provider line");}return line.isEmpty()?null:line.toString();
 }
}
