package tuke.sk.clearify.backend.sources;

import java.net.http.*;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import tuke.sk.clearify.backend.integration.*;
import tools.jackson.databind.json.JsonMapper;

@Component
public class TikaDocumentExtractor implements DocumentExtractor {
    private final BoundedHttp http;private final String baseUrl;private final int timeout;
    private final JsonMapper json=JsonMapper.builder().build();
    public TikaDocumentExtractor(BoundedHttp http,@Value("${clearify.tika.base-url:}") String baseUrl,
            @Value("${clearify.tika.timeout-seconds:20}") int timeout){this.http=http;this.baseUrl=baseUrl;this.timeout=Math.clamp(timeout,2,45);}
    @Override public Extraction extract(byte[] original,String filename){
        if(baseUrl.isBlank())return Extraction.limited("TIKA_NOT_CONFIGURED");
        try{
            String expected=DocumentFormats.mediaType(filename,false);
            if(original==null || original.length==0 || original.length>DocumentFormats.MAX_BYTES)return Extraction.limited("INVALID_DOCUMENT_SIZE");
            var request=HttpRequest.newBuilder(BoundedHttp.endpoint(baseUrl,"/rmeta/text"))
                    .timeout(Duration.ofSeconds(timeout)).header("Accept","application/json")
                    .header("Content-Type","application/octet-stream")
                    .PUT(HttpRequest.BodyPublishers.ofByteArray(original)).build();
            var response=http.send(request,timeout,1024*1024);
            if(response.statusCode()!=200)return Extraction.limited("DOCUMENT_EXTRACTION_FAILED");
            var root=json.readTree(response.body());
            if(!root.isArray() || root.isEmpty())return Extraction.limited("DOCUMENT_EXTRACTION_FAILED");
            var metadata=root.get(0);
            for(String name:metadata.propertyNames())if(name.toLowerCase().contains("exception") || (name.toLowerCase().contains("limit") && (name.toLowerCase().contains("reached") || name.toLowerCase().contains("exceeded"))))return Extraction.limited("PARTIAL_EXTRACTION_UNAVAILABLE");
            String detected=metadata.path("Content-Type").asString("").split(";",2)[0].strip();
            if(!expected.equals(detected))return Extraction.limited("DOCUMENT_TYPE_MISMATCH");
            String text=metadata.path("tk:content").asString(metadata.path("X-TIKA:content").asString("")).strip();
            if(text.isBlank())return Extraction.limited("NO_TEXT_LAYER_OR_UNREADABLE_DOCUMENT");
            if(text.length()>DocumentFormats.MAX_TEXT)return Extraction.limited("DOCUMENT_TEXT_LIMIT_EXCEEDED");
            return new Extraction(text,detected,null);
        }catch(IntegrationFailure error){return Extraction.limited(error.code());}
        catch(Exception error){return Extraction.limited("DOCUMENT_EXTRACTION_FAILED");}
    }
}
