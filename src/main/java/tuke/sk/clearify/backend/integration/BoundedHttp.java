package tuke.sk.clearify.backend.integration;

import java.net.URI;
import java.net.http.*;
import java.time.Duration;
import java.util.concurrent.*;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.stereotype.Component;

@Component
public class BoundedHttp {
    private final HttpClient client;
    public BoundedHttp(@Qualifier("sourceHttpClient") HttpClient client){this.client=client;}
    public HttpResponse<byte[]> send(HttpRequest request,int seconds,int maxBytes){
        var future=client.sendAsync(request,HttpResponse.BodyHandlers.limiting(HttpResponse.BodyHandlers.ofByteArray(),maxBytes));
        try{return future.get(seconds,TimeUnit.SECONDS);}
        catch(InterruptedException error){Thread.currentThread().interrupt();throw new IntegrationFailure("INTEGRATION_CANCELLED");}
        catch(TimeoutException error){throw new IntegrationFailure("INTEGRATION_TIMEOUT");}
        catch(ExecutionException error){throw new IntegrationFailure("INTEGRATION_UNAVAILABLE");}
        finally{if(!future.isDone())future.cancel(true);}
    }
    public static URI endpoint(String base,String path){
        try{
            URI uri=URI.create(base.replaceAll("/+$","")+path);
            if(uri.getHost()==null || uri.getUserInfo()!=null || uri.getFragment()!=null || uri.getQuery()!=null
                    || !("https".equals(uri.getScheme()) || "http".equals(uri.getScheme())))
                throw new IllegalArgumentException();
            return uri;
        }catch(RuntimeException error){throw new IntegrationFailure("INVALID_INTEGRATION_ENDPOINT");}
    }
}
@Configuration
class SourceHttpConfiguration {
    @Bean(defaultCandidate=false,destroyMethod="shutdownNow") HttpClient sourceHttpClient(){return HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).followRedirects(HttpClient.Redirect.NEVER).build();}
}
