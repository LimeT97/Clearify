package tuke.sk.clearify.persistence;
import org.springframework.boot.context.properties.ConfigurationProperties;
@ConfigurationProperties("clearify.database")
public record DatabaseSettings(boolean enabled,String url,String username,String password){
 @Override public String toString(){return "DatabaseSettings[enabled="+enabled+"]";}
}
