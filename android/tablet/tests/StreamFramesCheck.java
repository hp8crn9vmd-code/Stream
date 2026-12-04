package org.headswap.tablet;
import java.io.*;import java.nio.*;import java.util.*;
class StreamFramesCheck {
 public static void main(String[] args)throws Exception{
 byte[] inner=ByteBuffer.allocate(11).putShort((short)3).putShort((short)0).putInt(0x10004).put(new byte[]{1,2,3}).array();
 byte[] two=ByteBuffer.allocate(22).put(inner).put(inner).array();
 for(int split=0;split<=two.length;split++){
 ByteArrayOutputStream raw=new ByteArrayOutputStream();DataOutputStream out=new DataOutputStream(raw);
 for(byte[] x:new byte[][]{Arrays.copyOfRange(two,0,split),Arrays.copyOfRange(two,split,two.length)}){out.writeInt(1);out.writeInt(x.length);out.write(x);}
 DataInputStream in=new DataInputStream(new ByteArrayInputStream(raw.toByteArray()));StreamFrames f=new StreamFrames();int[] count={0};
 while(in.available()>0)f.next(in,(ch,type,body)->{if(type!=0x10004||!Arrays.equals(body,new byte[]{1,2,3}))throw new AssertionError();count[0]++;});
 if(count[0]!=2)throw new AssertionError();}
 System.out.println("23 split positions passed");}}
