package com.neurosound.app;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;

/** Finite, seekable 48 kHz stereo PCM. Samples are calculated on demand, not stored. */
public final class GeneratedPcm {
    public static final int RATE=48000, SECONDS=300, FRAMES=RATE*SECONDS, SIZE=44+FRAMES*4;
    private final String kind;
    private final byte[] header;
    public GeneratedPcm(String kind) {
        if (!kind.equals("alpha")&&!kind.equals("tone")&&!kind.equals("white")) throw new IllegalArgumentException("Unknown generated session");
        this.kind=kind;
        ByteBuffer b=ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN);
        b.put(new byte[]{'R','I','F','F'}).putInt(SIZE-8).put(new byte[]{'W','A','V','E','f','m','t',' '}).putInt(16);
        b.putShort((short)1).putShort((short)2).putInt(RATE).putInt(RATE*4).putShort((short)4).putShort((short)16);
        b.put(new byte[]{'d','a','t','a'}).putInt(SIZE-44);header=b.array();
    }
    public short sample(long frame,int channel) {
        if(frame<0||frame>=FRAMES||channel<0||channel>1)return 0;
        double fade=Math.min(1.0,Math.min(frame,FRAMES-1-frame)/(RATE*.5));
        double value;
        if(kind.equals("white")){
            long x=frame*2+channel+0x12345678L;x=(x^(x>>>30))*0xbf58476d1ce4e5b9L;x=(x^(x>>>27))*0x94d049bb133111ebL;x^=x>>>31;
            value=((x>>>11)*0x1.0p-53)*2-1;
        }else{double f=kind.equals("tone")?432:channel==0?200:210;value=Math.sin(2*Math.PI*f*(frame%RATE)/RATE);}
        return (short)Math.round(value*fade*32767*.12);
    }
    public int read(long position,byte[] target,int offset,int count) {
        if(position<0||position>=SIZE)return -1;
        int n=(int)Math.min(count,SIZE-position);int previous=-1;short s=0;
        for(int i=0;i<n;i++){int p=(int)position+i;if(p<44){target[offset+i]=header[p];continue;}int index=(p-44)/2;if(index!=previous){s=sample(index/2,index%2);previous=index;}target[offset+i]=(byte)(s>>(((p-44)&1)*8));}
        return n;
    }
}
