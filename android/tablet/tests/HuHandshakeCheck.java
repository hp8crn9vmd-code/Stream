package org.headswap.tablet;
import java.nio.*;
import java.util.*;
public final class HuHandshakeCheck {
    static int type(byte[] b){return ByteBuffer.wrap(b).getInt(12);}
    static byte[] body(byte[] b){return Arrays.copyOfRange(b,16,b.length);}
    static void check(boolean x){if(!x)throw new AssertionError();}
    public static void main(String[] args)throws Exception{
        List<byte[]> out=new ArrayList<>();
        HuHandshake h=new HuHandshake(720,1280,30,out::add);h.begin();
        check(type(out.get(0))==0x18001);
        h.accept(0x10004,HuHandshake.join(HuHandshake.str(4,"Samsung"),HuHandshake.str(14,"Test"),HuHandshake.str(20,"35")));
        byte[] auth=out.stream().filter(x->type(x)==0x18048).findFirst().get();
        String nonce=new HuHandshake.Fields(body(auth)).str(1).substring(4);
        byte[] init=out.stream().filter(x->type(x)==0x18007).findFirst().get();
        check(new HuHandshake.Fields(body(init)).number(2)==1280);
        h.accept(0x10008,HuHandshake.join(HuHandshake.num(1,720),HuHandshake.num(2,1280)));
        check(!h.started());
        h.accept(0x10049,HuHandshake.str(1,HuHandshake.md5("CARLIFESamsungTest35"+nonce)));
        check(h.started()&&h.width()==720&&h.height()==1280&&type(out.get(out.size()-1))==0x18009);
        int size=out.size();h.accept(0x10004,new byte[0]);check(out.size()==size);
        HuHandshake bad=new HuHandshake(1280,720,30,out::add);bad.begin();bad.accept(0x10004,new byte[0]);
        try{bad.accept(0x10049,HuHandshake.str(1,"wrong"));throw new AssertionError();}catch(java.io.IOException expected){}
        check(!bad.started());
        check(HuHandshake.fitSize(1080,2400)[1]<=1920);
        System.out.println("HuHandshakeCheck passed");
    }
}
