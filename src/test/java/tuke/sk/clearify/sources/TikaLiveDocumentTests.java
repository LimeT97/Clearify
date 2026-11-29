package tuke.sk.clearify.sources;

import java.io.*;
import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.zip.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import tuke.sk.clearify.backend.integration.BoundedHttp;
import tuke.sk.clearify.backend.sources.*;
import static org.junit.jupiter.api.Assertions.*;

@EnabledIfEnvironmentVariable(named="CLEARIFY_TIKA_TEST_URL",matches="http://127\\.0\\.0\\.1:[0-9]+")
class TikaLiveDocumentTests {
    private HttpClient client;private TikaDocumentExtractor tika;
    @BeforeEach void setup(){client=HttpClient.newHttpClient();tika=new TikaDocumentExtractor(new BoundedHttp(client),System.getenv("CLEARIFY_TIKA_TEST_URL"),30);}
    @AfterEach void close(){client.close();}
    @Test void txtPreservesActualUnicodeText(){var result=tika.extract("Pravidlá školy v Košiciach".getBytes(StandardCharsets.UTF_8),"policy.txt");assertTrue(result.usable(),result.limitation());assertTrue(result.text().contains("Košiciach"));}
    @Test void docxTextIsExtractedByTheRealParser()throws Exception{var result=tika.extract(docx(),"policy.docx");assertTrue(result.usable(),result.limitation());assertTrue(result.text().contains("Clearify DOCX policy"));}
    @Test void textLayerPdfIsExtractedByTheRealParser()throws Exception{var result=tika.extract(pdf(true),"policy.pdf");assertTrue(result.usable(),result.limitation());assertTrue(result.text().contains("Clearify PDF policy"));}
    @Test void pdfWithoutATextLayerIsNotFabricatedAsSuccessfulExtraction()throws Exception{var result=tika.extract(pdf(false),"scan.pdf");assertFalse(result.usable());assertEquals("NO_TEXT_LAYER_OR_UNREADABLE_DOCUMENT",result.limitation());}
    @Test void oversizedExtractedTextIsNotSilentlyTruncated(){var result=tika.extract("Policy text. ".repeat(6000).getBytes(StandardCharsets.UTF_8),"large.txt");assertFalse(result.usable());assertEquals("DOCUMENT_TEXT_LIMIT_EXCEEDED",result.limitation());}
    private static byte[] docx()throws Exception{
        var bytes=new ByteArrayOutputStream();
        try(var zip=new ZipOutputStream(bytes)){
            entry(zip,"[Content_Types].xml","<?xml version=\"1.0\"?><Types xmlns=\"http://schemas.openxmlformats.org/package/2006/content-types\"><Default Extension=\"rels\" ContentType=\"application/vnd.openxmlformats-package.relationships+xml\"/><Override PartName=\"/word/document.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml\"/></Types>");
            entry(zip,"_rels/.rels","<?xml version=\"1.0\"?><Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\"><Relationship Id=\"rId1\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument\" Target=\"word/document.xml\"/></Relationships>");
            entry(zip,"word/document.xml","<?xml version=\"1.0\"?><w:document xmlns:w=\"http://schemas.openxmlformats.org/wordprocessingml/2006/main\"><w:body><w:p><w:r><w:t>Clearify DOCX policy</w:t></w:r></w:p></w:body></w:document>");
        }return bytes.toByteArray();
    }
    private static void entry(ZipOutputStream zip,String name,String value)throws Exception{zip.putNextEntry(new ZipEntry(name));zip.write(value.getBytes(StandardCharsets.UTF_8));zip.closeEntry();}
    private static byte[] pdf(boolean text)throws Exception{
        String stream=text?"BT /F1 12 Tf 20 250 Td (Clearify PDF policy) Tj ET\n":"";
        var objects=List.of("<< /Type /Catalog /Pages 2 0 R >>","<< /Type /Pages /Count 1 /Kids [3 0 R] >>",
            "<< /Type /Page /Parent 2 0 R /MediaBox [0 0 300 300] /Resources << /Font << /F1 4 0 R >> >> /Contents 5 0 R >>",
            "<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica >>","<< /Length "+stream.length()+" >>\nstream\n"+stream+"endstream");
        var bytes=new ByteArrayOutputStream();bytes.write("%PDF-1.4\n".getBytes(StandardCharsets.ISO_8859_1));var offsets=new ArrayList<Integer>();
        for(int i=0;i<objects.size();i++){offsets.add(bytes.size());bytes.write(((i+1)+" 0 obj\n"+objects.get(i)+"\nendobj\n").getBytes(StandardCharsets.ISO_8859_1));}
        int xref=bytes.size();bytes.write("xref\n0 6\n0000000000 65535 f \n".getBytes(StandardCharsets.ISO_8859_1));
        for(int offset:offsets)bytes.write(String.format(Locale.ROOT,"%010d 00000 n \n",offset).getBytes(StandardCharsets.ISO_8859_1));
        bytes.write(("trailer\n<< /Size 6 /Root 1 0 R >>\nstartxref\n"+xref+"\n%%EOF\n").getBytes(StandardCharsets.ISO_8859_1));return bytes.toByteArray();
    }
}
