package tuke.sk.clearify.backend.sources;

import java.util.Locale;
import java.util.Map;
import static tuke.sk.clearify.backend.identity.IdentityAccess.failure;
import org.springframework.http.HttpStatus;

/** SRC-R04/R05: format support is narrower than the parser's capabilities. */
public final class DocumentFormats {
    public static final int MAX_BYTES=10*1024*1024,MAX_TEXT=60000;
    private static final Map<String,String> TYPES=Map.of("txt","text/plain","pdf","application/pdf","docx","application/vnd.openxmlformats-officedocument.wordprocessingml.document");
    private DocumentFormats(){}
    public static String mediaType(String filename,boolean custom){
        if(filename==null || filename.length()>250)throw failure(HttpStatus.BAD_REQUEST,"INVALID_FILENAME");
        String extension=filename.substring(filename.lastIndexOf('.')+1).toLowerCase(Locale.ROOT);
        if(!TYPES.containsKey(extension))throw failure(HttpStatus.UNSUPPORTED_MEDIA_TYPE,"UNSUPPORTED_DOCUMENT_FORMAT");
        if(custom && !extension.equals("txt") && !extension.equals("docx"))throw failure(HttpStatus.UNSUPPORTED_MEDIA_TYPE,"CUSTOM_CONTENT_REQUIRES_TXT_OR_DOCX");
        return TYPES.get(extension);
    }
}
