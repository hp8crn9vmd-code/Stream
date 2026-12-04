package org.headswap.tablet;

import java.io.DataInputStream;
import java.io.IOException;
import java.nio.ByteBuffer;

/** The outer USB/ADB records carry independent byte streams per CarLife channel. */
final class StreamFrames {
    interface Sink { void accept(int channel,int type,byte[] body) throws Exception; }
    private final Part[] parts=new Part[7];
    private static final int MAX_BODY=8*1024*1024;
    private static final class Part {
        final byte[] header;
        int used,position,type;
        byte[] body;
        Part(int channel){header=new byte[channel==1||channel==6?8:12];}
    }
    void next(DataInputStream in,Sink sink)throws Exception{
        int channel=in.readInt(), remaining=in.readInt();
        if(channel<1||channel>6||remaining<0||remaining>64*1024*1024)
            throw new IOException("USB/ADB: invalid outer header ch="+channel+" bytes="+remaining);
        Part p=parts[channel];
        if(p==null)parts[channel]=p=new Part(channel);
        while(remaining>0){
            if(p.body==null){
                int count=Math.min(remaining,p.header.length-p.used);
                in.readFully(p.header,p.used,count);p.used+=count;remaining-=count;
                if(p.used<p.header.length)continue;
                ByteBuffer h=ByteBuffer.wrap(p.header);
                int len=p.header.length==8?(h.getShort()&65535):h.getInt();
                p.type=h.getInt(p.header.length-4);
                if(len<0||len>MAX_BODY||p.type>>>16!=channel)
                    throw new IOException("USB/ADB: invalid message ch="+channel+" type="+Integer.toHexString(p.type)+" bytes="+len);
                p.body=new byte[len];
            }
            int count=Math.min(remaining,p.body.length-p.position);
            if(count>0)in.readFully(p.body,p.position,count);
            p.position+=count;remaining-=count;
            if(p.position==p.body.length){
                sink.accept(channel,p.type,p.body);
                p.body=null;p.used=0;p.position=0;
            }
        }
    }
}
