package com.neurosound.app;
import java.util.Arrays;
public final class GeneratedPcmTest{
 public static void main(String[] args){
  for(String kind:new String[]{"alpha","tone","white"}){
   GeneratedPcm p=new GeneratedPcm(kind);byte[] h=new byte[44];if(p.read(0,h,0,44)!=44||h[0]!='R'||h[8]!='W'||h[22]!=2)throw new AssertionError("WAV header");
   byte[] a=new byte[101],b=new byte[101];p.read(1234567,a,0,a.length);p.read(1234567,b,0,b.length);if(!Arrays.equals(a,b))throw new AssertionError("seek determinism");
   if(p.sample(0,0)!=0||p.sample(GeneratedPcm.FRAMES-1,1)!=0)throw new AssertionError("fade");
   int[] rising={0,0};for(int ch=0;ch<2;ch++)for(int i=GeneratedPcm.RATE;i<2*GeneratedPcm.RATE;i++){short s=p.sample(i,ch);if(Math.abs(s)>3933)throw new AssertionError("gain");if(p.sample(i-1,ch)<=0&&s>0)rising[ch]++;}
   if(kind.equals("alpha")&&(rising[0]!=200||rising[1]!=210))throw new AssertionError("channel frequency");
   if(kind.equals("tone")&&(rising[0]!=432||rising[1]!=432))throw new AssertionError("tone frequency");
   if(p.read(GeneratedPcm.SIZE,new byte[1],0,1)!=-1)throw new AssertionError("EOF");
  }
  System.out.println("Native PCM header, seek, fades, bounds and frequencies passed");
 }
}