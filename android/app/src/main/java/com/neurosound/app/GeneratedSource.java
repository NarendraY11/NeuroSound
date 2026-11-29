package com.neurosound.app;
import android.net.Uri;
import androidx.media3.common.C;
import androidx.media3.common.util.UnstableApi;
import androidx.media3.datasource.BaseDataSource;
import androidx.media3.datasource.DataSource;
import androidx.media3.datasource.DataSpec;
import androidx.media3.datasource.DefaultHttpDataSource;
import androidx.media3.datasource.TransferListener;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

@UnstableApi
public final class GeneratedSource extends BaseDataSource {
    private Uri uri; private GeneratedPcm pcm; private long pos,remaining; private boolean opened;
    public GeneratedSource(){super(false);}
    @Override public long open(DataSpec spec)throws IOException{
        transferInitializing(spec);
        uri=spec.uri;
        try{pcm=new GeneratedPcm(uri.getHost()==null?"":uri.getHost());}catch(IllegalArgumentException e){throw new IOException(e);}
        if(spec.position<0||spec.position>GeneratedPcm.SIZE)throw new IOException("Invalid position");
        pos=spec.position;remaining=GeneratedPcm.SIZE-pos;if(spec.length!=C.LENGTH_UNSET)remaining=Math.min(remaining,spec.length);
        opened=true;transferStarted(spec);return remaining;
    }
    @Override public int read(byte[] b,int off,int len)throws IOException{
        if(len==0)return 0;if(!opened||remaining==0)return C.RESULT_END_OF_INPUT;
        int n=pcm.read(pos,b,off,(int)Math.min(remaining,len));if(n<0)return C.RESULT_END_OF_INPUT;pos+=n;remaining-=n;bytesTransferred(n);return n;
    }
    @Override public Uri getUri(){return uri;}
    @Override public void close(){uri=null;pcm=null;if(opened){opened=false;transferEnded();}}
    public static final class Router implements DataSource {
        private final List<TransferListener> listeners=new ArrayList<>();private DataSource delegate;
        @Override public void addTransferListener(TransferListener listener){listeners.add(listener);if(delegate!=null)delegate.addTransferListener(listener);}
        @Override public long open(DataSpec spec)throws IOException{delegate="neuro".equals(spec.uri.getScheme())?new GeneratedSource():new DefaultHttpDataSource.Factory().createDataSource();for(TransferListener l:listeners)delegate.addTransferListener(l);return delegate.open(spec);}
        @Override public int read(byte[] b,int off,int len)throws IOException{return delegate==null?C.RESULT_END_OF_INPUT:delegate.read(b,off,len);}
        @Override public Uri getUri(){return delegate==null?null:delegate.getUri();}
        @Override public Map<String,List<String>> getResponseHeaders(){return delegate==null?Collections.emptyMap():delegate.getResponseHeaders();}
        @Override public void close()throws IOException{if(delegate!=null){try{delegate.close();}finally{delegate=null;}}}
    }
}
