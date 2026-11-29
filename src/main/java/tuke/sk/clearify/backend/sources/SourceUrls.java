package tuke.sk.clearify.backend.sources;

import java.net.*;
import java.util.Locale;
import org.springframework.http.HttpStatus;
import static tuke.sk.clearify.backend.identity.IdentityAccess.failure;

public final class SourceUrls {
    private SourceUrls(){}
    public static String validate(String value){
        try{
            if(value==null || value.length()>3000)throw new IllegalArgumentException();
            URI uri=URI.create(value.strip());String host=uri.getHost();
            if(host==null || !("https".equals(uri.getScheme())||"http".equals(uri.getScheme()))
                    || uri.getUserInfo()!=null || uri.getFragment()!=null || uri.getPort()>0 && uri.getPort()!=443 && uri.getPort()!=80)
                throw new IllegalArgumentException();
            String lower=host.toLowerCase(Locale.ROOT);
            if(lower.equals("localhost") || lower.endsWith(".localhost") || lower.endsWith(".local") || lower.endsWith(".internal") || !lower.contains("."))throw new IllegalArgumentException();
            for(InetAddress address:InetAddress.getAllByName(host))
                if(address.isAnyLocalAddress()||address.isLoopbackAddress()||address.isLinkLocalAddress()||address.isSiteLocalAddress()||address.isMulticastAddress()
                        || address.getAddress().length==16 && (address.getAddress()[0]&0xfe)==0xfc)throw new IllegalArgumentException();
            if(uri.getRawQuery()!=null){
                for(String part:uri.getRawQuery().split("&")){
                    String key=URLDecoder.decode(part.split("=",2)[0],java.nio.charset.StandardCharsets.UTF_8).toLowerCase(Locale.ROOT);
                    if(key.matches(".*(token|password|passwd|secret|credential|session|csrf|authorization|api.?key).*" ) || key.equals("code"))throw new IllegalArgumentException();
                }
            }
            return uri.toASCIIString();
        }catch(Exception error){throw failure(HttpStatus.BAD_REQUEST,"UNSUPPORTED_OR_SECRET_BEARING_SOURCE_URL");}
    }
    public static String origin(String url){URI value=URI.create(validate(url));return value.getScheme()+"://"+value.getAuthority();}
}
