package tuke.sk.clearify.sources;

import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;
import tuke.sk.clearify.backend.sources.*;
import static org.junit.jupiter.api.Assertions.*;

class SourceRulesTests {
    @Test void srcR04_acceptsOnlyApprovedDocumentFormats(){
        assertEquals("text/plain",DocumentFormats.mediaType("policy.txt",false));
        assertEquals("application/pdf",DocumentFormats.mediaType("policy.PDF",false));
        assertTrue(DocumentFormats.mediaType("policy.docx",false).contains("wordprocessingml"));
        for(String file:new String[]{"policy.doc","image.png","script.html","archive.zip"})assertThrows(ResponseStatusException.class,()->DocumentFormats.mediaType(file,false));
    }
    @Test void srcR05_customProcedureRequiresTxtOrDocx(){
        assertThrows(ResponseStatusException.class,()->DocumentFormats.mediaType("custom.pdf",true));
        assertDoesNotThrow(()->DocumentFormats.mediaType("custom.docx",true));
    }
    @Test void srcR08_secretBearingUrlsAreNotSourceData(){
        for(String url:new String[]{"https://user:password@93.184.216.34/policy","https://93.184.216.34/policy?access_token=secret","https://93.184.216.34/policy?code=secret","https://93.184.216.34/policy#session"})
            assertThrows(ResponseStatusException.class,()->SourceUrls.validate(url));
    }
    @Test void sourceRetrievalDoesNotTargetPrivateNetworkServices(){
        for(String url:new String[]{"http://localhost/policy","http://127.0.0.1/policy","http://10.1.2.3/policy","http://169.254.169.254/policy","file:///etc/passwd"})
            assertThrows(ResponseStatusException.class,()->SourceUrls.validate(url));
    }
}
