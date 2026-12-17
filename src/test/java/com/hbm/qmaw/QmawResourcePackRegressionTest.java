package com.hbm.qmaw;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.hbm.main.MainRegistry;
import org.apache.logging.log4j.LogManager;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.api.condition.EnabledOnJre;
import org.junit.jupiter.api.condition.JRE;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.zip.*;
import static org.junit.jupiter.api.Assertions.*;
@EnabledOnJre(JRE.JAVA_8)
class QmawResourcePackRegressionTest {
 @TempDir Path temp;
 static final String PAGE="Audited resource pack page";
 @BeforeAll static void bootstrap() throws Exception {QmawCompositionTest.bootstrap();MainRegistry.logger=LogManager.getLogger("QmawResourcePackRegressionTest");}
 static String json(String body){return "{\"name\":\""+PAGE+"\",\"title\":{\"en_us\":\"Title\"},\"content\":{\"en_us\":\""+body+"\"}}";}
 void seed(){QMAWLoader.registerJson("base.json",(JsonObject)new JsonParser().parse(json("original")));}
 void file(String path,String content)throws Exception{Path f=temp.resolve(path);Files.createDirectories(f.getParent());Files.write(f,content.getBytes(StandardCharsets.UTF_8));}
 String body(){return QMAWLoader.qmaw.get(PAGE).contents.get("en_us");}
 @Test void canonicalFolderOverridesBasePage()throws Exception {seed();file("assets/hbm/manual/nested/page.json",json("folder"));QMAWLoader.dissectFolder(temp.toFile());assertEquals("folder",body());}
 @Test void existingLegacyFolderFormatStillLoads()throws Exception {seed();file("assets/manual/page.json",json("legacy"));QMAWLoader.dissectFolder(temp.toFile());assertEquals("legacy",body());}
 @Test void zipFormatStillOverridesBasePage()throws Exception {seed();Path zip=temp.resolve("pack.zip");try(ZipOutputStream out=new ZipOutputStream(Files.newOutputStream(zip))){out.putNextEntry(new ZipEntry("assets/hbm/manual/page.json"));out.write(json("zip").getBytes(StandardCharsets.UTF_8));out.closeEntry();}QMAWLoader.dissectZip(zip.toFile());assertEquals("zip",body());}
}