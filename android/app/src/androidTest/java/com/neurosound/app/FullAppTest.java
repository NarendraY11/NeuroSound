package com.neurosound.app;
import android.net.Uri;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.core.app.ActivityScenario;
import androidx.test.platform.app.InstrumentationRegistry;
import org.junit.Test;
import org.junit.runner.RunWith;
import java.util.*;
import java.util.concurrent.*;
import static org.junit.Assert.*;

@RunWith(AndroidJUnit4.class)
public class FullAppTest {
 private String js(ActivityScenario<MainActivity> s,String code)throws Exception{
    CountDownLatch l=new CountDownLatch(1);String[] result={null};
    s.onActivity(a->a.web.evaluateJavascript(code,v->{result[0]=v;l.countDown();}));
    assertTrue(l.await(10,TimeUnit.SECONDS));return result[0];
 }
 @Test public void bundledRangesAndOrigin()throws Exception{
    BundledContent c=new BundledContent(InstrumentationRegistry.getInstrumentation().getTargetContext());
    android.webkit.WebResourceResponse r=c.serve(Uri.parse(BundledContent.ORIGIN+"/audio/mozart-12cf27480fef.ogg"),Collections.singletonMap("Range","bytes=0-3"),"GET");
    assertEquals(206,r.getStatusCode());byte[] b=new byte[4];assertEquals(4,r.getData().read(b));assertEquals("OggS",new String(b,java.nio.charset.StandardCharsets.US_ASCII));assertEquals(-1,r.getData().read());r.getData().close();
    assertEquals(403,c.serve(Uri.parse("https://example.com/"),Collections.emptyMap(),"GET").getStatusCode());
 }
 @Test public void fullInterfaceLoadsAndNavigates()throws Exception{
    try(ActivityScenario<MainActivity> s=ActivityScenario.launch(MainActivity.class)){
       String ready="false";for(int i=0;i<25;i++){ready=js(s,"Boolean(window.NeuroQuality && document.querySelector('#home'))");if("true".equals(ready))break;Thread.sleep(500);}assertEquals("true",ready);
       assertEquals("true",js(s,"(function(){if(document.querySelector('#onboard').open)document.querySelector('#onSkip').click();go('studio');return !document.querySelector('#studio').hidden && !!document.querySelector('#builderPlay');})()"));
       assertEquals("true",js(s,"(function(){go('library');return document.querySelectorAll('#library [data-record]').length===8;})()"));
       assertEquals("true",js(s,"(function(){go('more');return !!document.querySelector('a[href=\"/native-player\"]') && !!document.querySelector('#hindiGuide');})()"));
    }
 }
}
