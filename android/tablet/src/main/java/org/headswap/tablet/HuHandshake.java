package org.headswap.tablet;

import java.io.*;
import java.nio.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.text.SimpleDateFormat;
import java.util.*;

/** HU-side CarLife 4.2 handshake, adapted from pc-headunit/carlife_hu.py (GPL-3.0).
 * The neutral emulator profile does not pretend to be a particular physical car. */
final class HuHandshake {
    interface Wire { void send(byte[] bytes) throws IOException; }
    private final int requestedW,requestedH,fps;
    private final Wire wire;
    private boolean begun,gotInfo,authOK,videoOK,started;
    private int width,height;
    private String expected;
    HuHandshake(int w,int h,int fps,Wire wire){this.requestedW=w;this.requestedH=h;this.fps=fps;this.wire=wire;}
    static int[] fitSize(int w,int h){
        if(w<=0||h<=0)return new int[]{1280,720};
        double scale=Math.min(1.0,Math.min((w>=h?1920.0:1080.0)/w,(w>=h?1080.0:1920.0)/h));
        int a=((int)(w*scale))&~1,b=((int)(h*scale))&~1;
        if(a<(w>=h?640:480)||b<480)return w>=h?new int[]{1280,720}:new int[]{720,1280};
        return new int[]{a,b};
    }
    int width(){return width;} int height(){return height;} boolean started(){return started;}
    void begin() throws IOException{if(begun)throw new IOException("Handshake already started");begun=true;cmd(0x18001,join(num(1,4),num(2,2)));}
    void accept(int type,byte[] body)throws IOException{
        if(!begun)throw new IOException("Handshake not initialized");
        if(type==0x10004&&!gotInfo){
            Fields f=new Fields(body);
            String brand=f.str(4),model=f.str(14),sdk=f.str(20);
            String nonce=new SimpleDateFormat("yyyy-MM-dd-HH-mm-ss",Locale.US).format(new Date());
            expected=md5("CARLIFE"+brand+model+sdk+nonce);
            gotInfo=true;
            cmd(0x18027,join(str(1,"STREAM-HU"),str(2,"v2.3.4"),num(3,2055),str(4,"stream-hu"),num(5,0),num(6,0),num(7,0)));
            cmd(0x18003,join(str(1,"Android"),str(2,"stream-tablet"),str(13,"STREAM"),str(14,"CarLife HU emulator"),str(24,"v2.3.4")));
            cmd(0x18048,str(1,"2.0;"+nonce));
            cmd(0x1804c,new byte[0]);
            cmd(0x18007,join(num(1,requestedW),num(2,requestedH),num(3,fps),num(4,2)));
            String[] keys={"I_FRAME_INTERVAL","USB_MTU","MUSIC_HUD","BLUETOOTH_AUTO_CONNECT","FOCUS_UI","VOICE_WAKEUP","VOICE_MIC","CONNECT_TYPE","BLUETOOTH_INTERNAL_UI"};
            int[] vals={300,16384,1,0,0,1,0,2,0};
            ByteArrayOutputStream fc=new ByteArrayOutputStream();append(fc,num(1,keys.length));
            for(int i=0;i<keys.length;i++)append(fc,bytes(2,join(str(1,keys[i]),num(2,vals[i]))));
            cmd(0x18052,fc.toByteArray());
        }else if(type==0x10049&&gotInfo&&!authOK){
            authOK=expected.equals(new Fields(body).str(1));
            cmd(0x1804a,num(1,authOK?1:0));
            if(!authOK)throw new IOException("CarLife authentication response mismatch");
        }else if(type==0x10008&&gotInfo&&!videoOK){
            Fields f=new Fields(body);int w=f.number(1),h=f.number(2);
            if(w<1||h<1||w>4096||h>4096||(long)w*h>8_294_400L)throw new IOException("Invalid negotiated video dimensions");
            width=w;height=h;videoOK=true;
        }
        if(authOK&&videoOK&&!started){cmd(0x18009,new byte[0]);started=true;}
    }
    private void cmd(int type,byte[] b)throws IOException{
        wire.send(ByteBuffer.allocate(16+b.length).putInt(1).putInt(8+b.length).putShort((short)b.length).putShort((short)0).putInt(type).put(b).array());
    }
    static String md5(String s)throws IOException{try{byte[] d=MessageDigest.getInstance("MD5").digest(s.getBytes(StandardCharsets.UTF_8));StringBuilder b=new StringBuilder();for(byte v:d)b.append(String.format(Locale.US,"%02x",v&255));return b.toString();}catch(Exception e){throw new IOException(e);}}
    static void append(ByteArrayOutputStream o,byte[] b){o.write(b,0,b.length);}
    static byte[] join(byte[]... bs){ByteArrayOutputStream o=new ByteArrayOutputStream();for(byte[] b:bs)append(o,b);return o.toByteArray();}
    static void varint(ByteArrayOutputStream o,int v){while((v&~127)!=0){o.write((v&127)|128);v>>>=7;}o.write(v);}
    static byte[] num(int n,int v){ByteArrayOutputStream o=new ByteArrayOutputStream();varint(o,n<<3);varint(o,v);return o.toByteArray();}
    static byte[] str(int n,String s){return bytes(n,s.getBytes(StandardCharsets.UTF_8));}
    static byte[] bytes(int n,byte[] b){ByteArrayOutputStream o=new ByteArrayOutputStream();varint(o,(n<<3)|2);varint(o,b.length);append(o,b);return o.toByteArray();}
    static final class Fields {
        private final Map<Integer,Object> values=new HashMap<>();
        Fields(byte[] body)throws IOException{
            ByteBuffer b=ByteBuffer.wrap(body);
            while(b.hasRemaining()){
                int tag=read(b),n=tag>>>3,kind=tag&7;if(n==0)throw new IOException("Invalid protobuf field");
                if(kind==0)values.put(n,read(b));
                else if(kind==2){int l=read(b);if(l<0||l>b.remaining())throw new IOException("Truncated protobuf");byte[] data=new byte[l];b.get(data);values.put(n,data);}
                else if(kind==1||kind==5){int l=kind==1?8:4;if(b.remaining()<l)throw new IOException("Truncated fixed field");b.position(b.position()+l);}
                else throw new IOException("Unsupported protobuf wire type "+kind);
            }
        }
        private static int read(ByteBuffer b)throws IOException{int v=0;for(int i=0;i<35&&b.hasRemaining();i+=7){int x=b.get()&255;if(i==28&&(x&240)!=0)throw new IOException("Varint overflow");v|=(x&127)<<i;if(x<128)return v;}throw new IOException("Truncated varint");}
        String str(int n){Object o=values.get(n);return o instanceof byte[]?new String((byte[])o,StandardCharsets.UTF_8):"";}
        int number(int n){Object o=values.get(n);return o instanceof Integer?(Integer)o:0;}
    }
}
