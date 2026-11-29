package tuke.sk.clearify.backend.sources;

import java.time.*;
import java.util.List;

public interface WebRetriever {
    enum Outcome { CAPTURED,AUTH_REQUIRED,NO_RESULT,ACCESS_UNAVAILABLE,FAILED }
    record Page(String url,String title,String text,LocalDate publishedOn) {
        @Override public String toString(){return "Page[content withheld]";}
    }
    record Retrieval(Outcome outcome,List<Page> pages,String limitation) {
        public static Retrieval limited(Outcome outcome,String code){return new Retrieval(outcome,List.of(),code);}
    }
    record Browser(String providerId,String interactiveUrl,Instant expiresAt) {
        @Override public String toString(){return "Browser[access details withheld]";}
    }
    Retrieval scrape(String url);
    Retrieval search(String query);
    Browser openManualBrowser(String url);
    Retrieval captureManualBrowser(Browser browser,String expectedOrigin);
    void closeManualBrowser(Browser browser);
}
