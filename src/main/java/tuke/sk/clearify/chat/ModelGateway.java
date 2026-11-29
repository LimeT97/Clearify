package tuke.sk.clearify.chat;
import java.io.InputStream;
import java.util.List;
import java.util.Map;
public interface ModelGateway {
 record Timing(long firstTokenMs,long totalMs) {}
 interface Output {
  boolean active();
  void attach(InputStream body);
  void text(String value) throws Exception;
 }
 Timing stream(List<Map<String,String>> messages,Output output) throws Exception;
 class Failure extends Exception {
  final String code;
  public Failure(String code,String message){super(message);this.code=code;}
 }
}
