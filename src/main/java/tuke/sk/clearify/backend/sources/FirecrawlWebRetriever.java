package tuke.sk.clearify.backend.sources;

import java.net.URI;
import java.net.http.*;
import java.time.*;
import java.util.*;
import java.util.regex.Pattern;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import tuke.sk.clearify.backend.integration.*;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

@Component
public class FirecrawlWebRetriever implements WebRetriever {
    private final BoundedHttp http;private final String base,key;private final int timeout;
    private final JsonMapper json=JsonMapper.builder().build();
    private static final Pattern LOGIN=Pattern.compile("(?is)<input[^>]+(?:type\\s*=\\s*['\"]?password|autocomplete\\s*=\\s*['\"]?(?:current-password|one-time-code))|<form[^>]+action\\s*=\\s*['\"][^'\"]*(?:login|signin|sign-in)");
    public FirecrawlWebRetriever(BoundedHttp http,@Value("${clearify.firecrawl.base-url:https://api.firecrawl.dev/v2}") String base,
            @Value("${clearify.firecrawl.api-key:}") String key,@Value("${clearify.firecrawl.timeout-seconds:30}") int timeout){
        this.http=http;this.base=base;this.key=key;this.timeout=Math.clamp(timeout,2,45);
    }
    @Override public Retrieval scrape(String url){
        String valid=SourceUrls.validate(url);
        try{
            var root=call("POST","/scrape",Map.of("url",valid,"formats",List.of("markdown","html"),"onlyMainContent",true,"timeout",timeout*1000));
            var page=root.path("data");int status=page.path("metadata").path("statusCode").asInt(200);
            if(status==401 || LOGIN.matcher(page.path("html").asString("")).find())return Retrieval.limited(Outcome.AUTH_REQUIRED,"MANUAL_SIGN_IN_REQUIRED");
            if(status>=400)return Retrieval.limited(Outcome.ACCESS_UNAVAILABLE,"SOURCE_ACCESS_UNAVAILABLE");
            Page captured=page(page,valid);
            return captured==null?Retrieval.limited(Outcome.NO_RESULT,"NO_USABLE_PAGE_CONTENT"):new Retrieval(Outcome.CAPTURED,List.of(captured),null);
        }catch(IntegrationFailure error){return Retrieval.limited(Outcome.FAILED,error.code());}
        catch(RuntimeException invalid){return Retrieval.limited(Outcome.FAILED,"INVALID_SOURCE_CAPTURE");}
    }
    @Override public Retrieval search(String query){
        if(query==null || query.isBlank() || query.length()>2000)return Retrieval.limited(Outcome.FAILED,"INVALID_SEARCH_QUERY");
        try{
            var root=call("POST","/search",Map.of("query",query,"limit",3,"sources",List.of("web"),"scrapeOptions",Map.of("formats",List.of("markdown","html"))));
            if(!root.path("data").path("web").isArray())throw new IntegrationFailure("INVALID_FIRECRAWL_RESPONSE");
            var pages=new ArrayList<Page>();
            for(var item:root.path("data").path("web")){
                if(item.path("metadata").path("statusCode").asInt(200)>=400 || LOGIN.matcher(item.path("html").asString("")).find())continue;
                try{Page page=page(item,item.path("url").asString(""));if(page!=null)pages.add(page);}catch(org.springframework.web.server.ResponseStatusException invalid){/* A secret/private URL is not retained as public evidence. */}
            }
            return pages.isEmpty()?Retrieval.limited(Outcome.NO_RESULT,"NO_RELEVANT_RESULT"):new Retrieval(Outcome.CAPTURED,List.copyOf(pages),null);
        }catch(IntegrationFailure error){return Retrieval.limited(Outcome.FAILED,error.code());}
    }
    private Page page(JsonNode page,String fallback){
        String text=page.path("markdown").asString("").strip();
        if(text.isBlank())return null;
        if(text.length()>DocumentFormats.MAX_TEXT)throw new IntegrationFailure("WEB_CONTENT_LIMIT_EXCEEDED");
        var metadata=page.path("metadata");
        String url=SourceUrls.validate(metadata.path("url").asString(metadata.path("sourceURL").asString(fallback)));
        String title=metadata.path("title").asString(page.path("title").asString("Webový zdroj"));
        if(title.isBlank() || title.length()>250)title="Webový zdroj";
        LocalDate date=null;
        for(String field:List.of("publishedTime","article:published_time","datePublished","publishedDate")){
            String value=metadata.path(field).asString("");
            try{date=value.length()==10?LocalDate.parse(value):OffsetDateTime.parse(value).toLocalDate();break;}catch(Exception unknown){}
        }
        return new Page(url,title,text,date);
    }
    @Override public Browser openManualBrowser(String url){
        String valid=SourceUrls.validate(url);
        var root=call("POST","/interact",Map.of("ttl",300,"activityTtl",300,"streamWebView",true));
        String id=root.path("id").asString(""),link=root.path("interactiveLiveViewUrl").asString("");
        URI view;
        try{view=URI.create(link);if(!"https".equals(view.getScheme()) || view.getHost()==null || !(view.getHost().equals("firecrawl.dev")||view.getHost().endsWith(".firecrawl.dev")))throw new IllegalArgumentException();}
        catch(Exception invalid){throw new IntegrationFailure("INVALID_BROWSER_HANDOFF");}
        if(!id.matches("[A-Za-z0-9_-]{1,150}"))throw new IntegrationFailure("INVALID_BROWSER_HANDOFF");
        Instant expires;
        try{expires=Instant.parse(root.path("expiresAt").asString(""));}catch(Exception absent){expires=Instant.now().plusSeconds(300);}
        var browser=new Browser(id,link,expires);
        try{execute(browser,"await page.goto("+json.writeValueAsString(valid)+", {waitUntil: 'domcontentloaded', timeout: 20000});");return browser;}
        catch(RuntimeException error){try{closeManualBrowser(browser);}catch(RuntimeException ignored){}throw error;}
    }
    @Override public Retrieval captureManualBrowser(Browser browser,String expectedOrigin){
        String script="""
            const capture = await page.evaluate(() => {
              const locked = !!document.querySelector('input[type="password"],input[autocomplete="one-time-code"],input[autocomplete="current-password"]');
              if (locked) return {kind:'clearify-content', pending:true};
              const body = document.body.cloneNode(true);
              body.querySelectorAll('script,style,input,textarea,select,form,[hidden],[aria-hidden="true"]').forEach(node => node.remove());
              return {kind:'clearify-content',pending:false,url:location.href,title:document.title,text:body.innerText || body.textContent};
            });
            console.log(JSON.stringify(capture));
            """;
        try{
            var result=execute(browser,script);
            String output=result.path("stdout").asString(result.path("result").asString(""));
            var capture=json.readTree(output.strip());
            if(!"clearify-content".equals(capture.path("kind").asString("")))return Retrieval.limited(Outcome.FAILED,"INVALID_CONTENT_CAPTURE");
            if(capture.path("pending").asBoolean(true))return Retrieval.limited(Outcome.AUTH_REQUIRED,"MANUAL_SIGN_IN_PENDING");
            String url=SourceUrls.validate(capture.path("url").asString(""));
            if(!SourceUrls.origin(url).equals(expectedOrigin) || URI.create(url).getRawQuery()!=null)return Retrieval.limited(Outcome.AUTH_REQUIRED,"RETURN_TO_AUTHORIZED_CONTENT_PAGE");
            String text=capture.path("text").asString("").strip();
            if(text.isBlank() || text.length()>DocumentFormats.MAX_TEXT)return Retrieval.limited(Outcome.FAILED,"INVALID_CAPTURE_SIZE");
            String title=capture.path("title").asString("Interný zdroj");
            return new Retrieval(Outcome.CAPTURED,List.of(new Page(url,title.length()>250?"Interný zdroj":title,text,null)),null);
        }catch(IntegrationFailure error){return Retrieval.limited(Outcome.FAILED,error.code());}
        catch(Exception invalid){return Retrieval.limited(Outcome.FAILED,"INVALID_CONTENT_CAPTURE");}
    }
    @Override public void closeManualBrowser(Browser browser){call("DELETE","/interact/"+browser.providerId(),null);}
    private JsonNode execute(Browser browser,String code){
        var result=call("POST","/interact/"+browser.providerId()+"/execute",Map.of("code",code,"language","node","timeout",Math.min(timeout,25)));
        if(result.hasNonNull("error") || result.path("killed").asBoolean(false) || result.path("exitCode").asInt(0)!=0)throw new IntegrationFailure("BROWSER_ACTION_FAILED");
        return result;
    }
    private JsonNode call(String method,String path,Object data){
        if(key.isBlank())throw new IntegrationFailure("FIRECRAWL_NOT_CONFIGURED");
        var request=HttpRequest.newBuilder(BoundedHttp.endpoint(base,path)).timeout(Duration.ofSeconds(timeout))
                .header("Authorization","Bearer "+key).header("Accept","application/json");
        if(data!=null)request.header("Content-Type","application/json");
        request.method(method,data==null?HttpRequest.BodyPublishers.noBody():HttpRequest.BodyPublishers.ofString(json.writeValueAsString(data)));
        var response=http.send(request.build(),timeout,2*1024*1024);
        if(response.statusCode()==401 || response.statusCode()==403)throw new IntegrationFailure("FIRECRAWL_AUTHENTICATION_FAILED");
        if(response.statusCode()==402)throw new IntegrationFailure("FIRECRAWL_CREDITS_UNAVAILABLE");
        if(response.statusCode()==429)throw new IntegrationFailure("FIRECRAWL_RATE_LIMITED");
        if(response.statusCode()<200 || response.statusCode()>=300)throw new IntegrationFailure("FIRECRAWL_UNAVAILABLE");
        try{var result=json.readTree(response.body());if(!result.path("success").asBoolean(false))throw new IntegrationFailure("FIRECRAWL_FAILED");return result;}
        catch(IntegrationFailure error){throw error;}
        catch(Exception invalid){throw new IntegrationFailure("INVALID_FIRECRAWL_RESPONSE");}
    }
}
