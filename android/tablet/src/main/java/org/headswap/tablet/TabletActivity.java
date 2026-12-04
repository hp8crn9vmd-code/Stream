package org.headswap.tablet;

import android.app.*;
import android.content.*;
import android.hardware.usb.*;
import android.media.*;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.net.*;
import java.nio.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.*;

public class TabletActivity extends Activity implements SurfaceHolder.Callback {
    private UsbManager usb;
    private SurfaceView screen;
    private TextView status;
    private FrameLayout panel;
    private LinearLayout welcome;
    private Button home, back;
    private int dp(int value){return Math.round(value*getResources().getDisplayMetrics().density);}
    private void cockpit(boolean live){
        welcome.setVisibility(live?View.GONE:View.VISIBLE);
        home.setEnabled(live);back.setEnabled(live);
        home.setAlpha(live?1f:0.45f);back.setAlpha(live?1f:0.45f);
    }
    private void connections(){
        new AlertDialog.Builder(this).setTitle("اتصال الهاتف")
            .setItems(new String[]{"USB","CarLife Wi-Fi","ADB Wi-Fi"},(dialog,index)->{
                if(index==0)choose();else if(index==1)directWifi();else wireless();
            }).show();
    }
    @Override public void onWindowFocusChanged(boolean focus){
        super.onWindowFocusChanged(focus);
        if(focus)getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY |
            View.SYSTEM_UI_FLAG_FULLSCREEN | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION);
    }
    private final ExecutorService writer = Executors.newSingleThreadExecutor();
    private volatile Session current;
    private volatile int generation;
    private int width=1280, height=720;
    private static final String PERMISSION="org.stream.carlife.tablet.USB_PERMISSION";
    private final BroadcastReceiver events=new BroadcastReceiver() {
        public void onReceive(Context context, Intent intent) {
            if (PERMISSION.equals(intent.getAction())) {
                UsbDevice d=intent.getParcelableExtra(UsbManager.EXTRA_DEVICE);
                if (d!=null && usb.hasPermission(d)) start(d);
                else status.setText("USB permission denied");
            } else if (UsbManager.ACTION_USB_DEVICE_DETACHED.equals(intent.getAction())) {
                UsbDevice d=intent.getParcelableExtra(UsbManager.EXTRA_DEVICE);
                Session s=current;
                if(s!=null && d!=null && d.equals(s.device) && accessory(d)) stopSession();
            }
        }
    };
    public void onCreate(Bundle b) {
        super.onCreate(b);
        usb=(UsbManager)getSystemService(USB_SERVICE);
        LinearLayout layout=new LinearLayout(this); layout.setOrientation(1); setContentView(layout);
        layout.setBackgroundColor(0xff10191e);
        panel=new FrameLayout(this); panel.setBackgroundColor(0xff000000);
        layout.addView(panel,new LinearLayout.LayoutParams(-1,0,1));
        screen=new SurfaceView(this); panel.addView(screen); screen.getHolder().addCallback(this);
        welcome=new LinearLayout(this);welcome.setOrientation(LinearLayout.VERTICAL);
        welcome.setGravity(Gravity.CENTER);welcome.setBackgroundColor(0xff10191e);
        panel.addView(welcome,new FrameLayout.LayoutParams(-1,-1));
        TextView title=new TextView(this);title.setText("STREAM CarLife");title.setTextColor(0xffe4f6f0);title.setTextSize(34);
        welcome.addView(title);
        TextView version=new TextView(this);version.setTextColor(0xff7f9a97);version.setTextSize(13);
        try{version.setText("v"+getPackageManager().getPackageInfo(getPackageName(),0).versionName+" • AutoBridge");}catch(Exception ignored){}
        welcome.addView(version);
        status=new TextView(this);status.setGravity(Gravity.CENTER);status.setPadding(dp(18),dp(8),dp(18),dp(16));
        status.setTextColor(0xffbed2d0);status.setTextSize(17);welcome.addView(status);
        status.setText("اختر طريقة الاتصال لعرض تطبيقات الهاتف");
        button(welcome,"اتصال الهاتف",this::connections);
        LinearLayout bar=new LinearLayout(this);bar.setGravity(Gravity.CENTER);bar.setBackgroundColor(0xff17272b);
        layout.addView(bar,new LinearLayout.LayoutParams(-1,dp(56)));
        home=button(bar,"الرئيسية",()->key(1));back=button(bar,"رجوع",()->key(14));
        button(bar,"الاتصال",this::connections);
        button(bar,"الحالة",()->new AlertDialog.Builder(this).setTitle("حالة الشاشة")
            .setMessage(status.getText()).setPositiveButton("إغلاق",null).show());
        cockpit(false);
        panel.addOnLayoutChangeListener((v,l,t,r,bt,ol,ot,or,ob)->fit());
        screen.setOnTouchListener((v,e)->{
            int action=e.getActionMasked();
            if(action==MotionEvent.ACTION_POINTER_DOWN || action==MotionEvent.ACTION_POINTER_UP){
                if(e.getActionIndex()>1 || e.getPointerCount()>2)return true;
            }else if(action!=MotionEvent.ACTION_MOVE && action!=MotionEvent.ACTION_DOWN &&
                     action!=MotionEvent.ACTION_UP && action!=MotionEvent.ACTION_CANCEL)return true;
            int x=TouchGeometry.pixel(e.getX(0),v.getWidth(),width);
            int y=TouchGeometry.pixel(e.getY(0),v.getHeight(),height);
            int encoded=action==MotionEvent.ACTION_CANCEL?MotionEvent.ACTION_UP:e.getAction();
            if(e.getPointerCount()>=2 && action!=MotionEvent.ACTION_CANCEL){
                send(6,0x68001,encoded,x,y,TouchGeometry.pixel(e.getX(1),v.getWidth(),width),
                    TouchGeometry.pixel(e.getY(1),v.getHeight(),height));
            }else send(6,0x68001,encoded,x,y);
            return true;
        });
        IntentFilter f=new IntentFilter(PERMISSION); f.addAction(UsbManager.ACTION_USB_DEVICE_DETACHED); registerReceiver(events,f);
    }
    Button button(LinearLayout bar,String label,Runnable fn){Button b=new Button(this);b.setText(label);b.setTextColor(0xffe8faf5);b.setTextSize(15);b.setAllCaps(false);
        b.setMinWidth(0);b.setMinimumWidth(0);b.setPadding(dp(12),0,dp(12),0);
        android.graphics.drawable.GradientDrawable bg=new android.graphics.drawable.GradientDrawable();
        bg.setCornerRadius(dp(12));bg.setColor(0xff244549);
        b.setBackground(new android.graphics.drawable.RippleDrawable(android.content.res.ColorStateList.valueOf(0x4478dfc8),bg,null));
        LinearLayout.LayoutParams params=new LinearLayout.LayoutParams(-2,dp(48));params.setMargins(dp(2),0,dp(2),0);
        bar.addView(b,params);b.setOnClickListener(v->fn.run());return b;}
    void fit(){if(panel.getWidth()==0)return; float scale=Math.min(panel.getWidth()/(float)width,panel.getHeight()/(float)height);
        screen.setLayoutParams(new FrameLayout.LayoutParams(Math.max(1,(int)(width*scale)),Math.max(1,(int)(height*scale)),Gravity.CENTER));}
    void choose(){List<UsbDevice> ds=new ArrayList<>(usb.getDeviceList().values());
        if(ds.isEmpty()){status.setText("لم يظهر جهاز USB. تحقق من OTG واتجاه الكابل.");return;}
        String[] names=new String[ds.size()]; for(int i=0;i<names.length;i++)names[i]=ds.get(i).getDeviceName()+" "+ds.get(i).getProductName();
        new AlertDialog.Builder(this).setTitle("اختر الهاتف").setItems(names,(dialog,i)->request(ds.get(i))).show();}
    private final Handler usbHandler=new Handler(Looper.getMainLooper());
    private boolean awaitingAccessory;
    private long accessoryDeadline;
    private final Runnable findAccessory=new Runnable(){
        public void run(){
            if(!awaitingAccessory || isDestroyed())return;
            for(UsbDevice candidate:usb.getDeviceList().values()){
                if(accessory(candidate)){
                    awaitingAccessory=false;
                    request(candidate);
                    return;
                }
            }
            if(SystemClock.elapsedRealtime()<accessoryDeadline)usbHandler.postDelayed(this,350);
            else{
                awaitingAccessory=false;
                status.setText("لم يعد الهاتف كملحق USB. تحقق من اختيار AutoBridge وأعد الاتصال.");
            }
        }
    };
    void request(UsbDevice d){if(usb.hasPermission(d))start(d);else usb.requestPermission(d,PendingIntent.getBroadcast(this,0,new Intent(PERMISSION).setPackage(getPackageName()),PendingIntent.FLAG_MUTABLE|PendingIntent.FLAG_UPDATE_CURRENT));}
    void stopSession(){awaitingAccessory=false;usbHandler.removeCallbacks(findAccessory);cockpit(false);status.setText("انتهت الجلسة");generation++;Session s=current;current=null;if(s!=null)s.closeLink();screen.setKeepScreenOn(false);}
    void start(UsbDevice d){stopSession(); int token=generation;
        if(!screen.getHolder().getSurface().isValid()){status.setText("الشاشة غير جاهزة");return;}
        UsbDeviceConnection c=usb.openDevice(d);if(c==null){status.setText("تعذر فتح USB");return;}
        launch(new Session(d,c,token));
    }
    void directWifi(){
        EditText address=new EditText(this);
        address.setSingleLine();
        address.setHint("عنوان الهاتف اختياري");
        new AlertDialog.Builder(this).setTitle("CarLife Wi-Fi")
            .setMessage("1) شغّل نقطة الاتصال (Hotspot) على الهاتف ووصّل التابلت بها.\n2) في AutoBridge: الإعدادات ← لاسلكي ← Hotspot on the phone ← «انتظار السيارة عبر Wi-Fi».\n3) اترك العنوان فارغًا واضغط اتصال.")
            .setView(address).setPositiveButton("اتصال",(dialog,i)->{
                if(!screen.getHolder().getSurface().isValid()){status.setText("الشاشة غير جاهزة");return;}
                stopSession();
                Session session=new Session(null,null,generation);
                session.wifiHost=address.getText().toString().trim();
                launch(session);
            }).setNegativeButton("إلغاء",null).show();
    }
    void wireless(){
        adbForm(true);
    }
    EditText field(LinearLayout form,String hint,int type){
        EditText input=new EditText(this);
        input.setSingleLine();input.setInputType(type);input.setHint(hint);form.addView(input);return input;
    }
    void adbForm(boolean pairing){
        LinearLayout form=new LinearLayout(this);form.setOrientation(1);
        EditText host=field(form,"عنوان IP للهاتف",17);
        host.setText(getPreferences(0).getString("adbHost",""));
        EditText port=field(form,pairing?"منفذ الاقتران":"منفذ الاتصال",2);
        EditText code=pairing?field(form,"رمز الاقتران (6 أرقام)",18):null;
        AlertDialog dialog=new AlertDialog.Builder(this).setTitle(pairing?"اقتران ADB عبر Wi-Fi":"الاتصال بهاتف مقترن")
            .setMessage(pairing?"افتح التصحيح اللاسلكي على الهاتف واختر الاقتران باستخدام رمز.":"أدخل المنفذ من صفحة التصحيح اللاسلكي الرئيسية.")
            .setView(form).setPositiveButton(pairing?"اقتران":"اتصال",null)
            .setNeutralButton(pairing?"مقترن مسبقًا":"اقتران جديد",(v,k)->adbForm(!pairing)).setNegativeButton("إلغاء",null).create();
        dialog.show();
        dialog.getButton(-1).setOnClickListener(v->{
            String ip=host.getText().toString().trim(),pin=pairing?code.getText().toString():"";
            if(!android.util.Patterns.IP_ADDRESS.matcher(ip).matches()){host.setError("عنوان IP غير صالح");return;}
            int number;
            try{number=Integer.parseInt(port.getText().toString());if(number<1||number>65535)throw new NumberFormatException();}
            catch(NumberFormatException e){port.setError("أدخل منفذًا صالحًا");return;}
            if(pairing&&!pin.matches("[0-9]{6}")){code.setError("أدخل الأرقام الستة");return;}
            dialog.dismiss();stopSession();int token=generation;
            getPreferences(0).edit().putString("adbHost",ip).apply();
            if(pairing){
                status.setText("جارٍ الاقتران بالهاتف…");
                new Thread(()->{try{TabletAdb.pair(this,ip,number,pin);
                    runOnUiThread(()->{if(token==generation&&!isDestroyed()){status.setText("تم الاقتران");adbForm(false);}});
                }catch(Exception e){runOnUiThread(()->{if(token==generation)status.setText("تعذّر الاقتران. تحقق من الشبكة والمنفذ واطلب رمزًا جديدًا.");});}}).start();
            }else{
                Session session=new Session(null,null,generation);session.wifiHost=ip;session.adbPort=number;launch(session);
            }
        });
    }
    void launch(Session s){
        current=s;screen.setKeepScreenOn(true);
        new Thread(()->{try{s.run();}catch(Exception e){s.failed(e);}
            finally{s.release();runOnUiThread(()->{if(current==s){current=null;cockpit(false);screen.setKeepScreenOn(false);}});}
        },"CarLife-link").start();
    }
    void key(int k){send(6,0x68008,k);}
    void send(int ch,int type,int... values){Session s=current;if(s!=null && s.ready)writer.execute(()->{if(current==s)try{s.message(ch,type,values);}catch(Exception e){s.note(e.getMessage());s.closeLink();}});}
    public void surfaceCreated(SurfaceHolder h){} public void surfaceChanged(SurfaceHolder h,int f,int w,int ht){}
    public void surfaceDestroyed(SurfaceHolder h){stopSession();}
    public void onDestroy(){stopSession();unregisterReceiver(events);writer.shutdownNow();super.onDestroy();}
    static boolean accessory(UsbDevice d){return d.getVendorId()==0x18d1 && (d.getProductId()==0x2d00||d.getProductId()==0x2d01);}
    interface RunnableFrame { void accept() throws Exception; }
    final class Session {
        final UsbDevice device;final UsbDeviceConnection conn;final int token;
        UsbEndpoint in,out; MediaCodec decoder;volatile boolean ready;int w=1280,h=720;
        final HuHandshake handshake;
        final AudioTrack[] tracks=new AudioTrack[5];
        Session(UsbDevice d,UsbDeviceConnection c,int t){device=d;conn=c;token=t;
            int[] size=HuHandshake.fitSize(panel.getWidth(),panel.getHeight());
            handshake=new HuHandshake(size[0],size[1],30,this::write);
        }
        void note(String m){runOnUiThread(()->{if(token==generation)status.setText(m);});}
        void failed(Exception e){
            String text=String.valueOf(e.getMessage());
            if(text.contains("CERTIFICATE_UNKNOWN")||text.contains("CERTIFICATE_REQUIRED")||e instanceof javax.net.ssl.SSLException){
                note("الهاتف لا يعرف هذا التابلت (الاقتران غير موجود أو انمسح بعد إعادة تثبيت التطبيق). أعد الاقتران برمز جديد.");
                runOnUiThread(()->{if(token==generation&&!isDestroyed())adbForm(true);});
            }else if(e instanceof ConnectException||e instanceof SocketTimeoutException||e instanceof NoRouteToHostException){
                note("تعذّر الوصول إلى الهاتف. تأكد أن الجهازين على نفس الشبكة وأن رقم المنفذ هو الظاهر الآن في التصحيح اللاسلكي.");
            }else note("CarLife: "+text);
        }
        volatile ServerSocket listener;
        volatile Socket peer;
        String wifiHost;
        int adbPort;
        volatile TabletAdb adb;
        final TabletAdb.Channel[] streams=new TabletAdb.Channel[7];
        volatile DatagramSocket discovery;
        final Socket[] channels=new Socket[7];
        void runWifi() throws Exception {
            String host=wifiHost;
            if(host.isEmpty()){
                note("جارٍ اكتشاف AutoBridge على شبكة الهاتف");
                discovery=new DatagramSocket(7999);
                discovery.setSoTimeout(1000);
                long deadline=android.os.SystemClock.elapsedRealtime()+30000;
                byte[] bytes=new byte[64];
                while(token==generation && host.isEmpty()){
                    if(android.os.SystemClock.elapsedRealtime()>deadline)throw new IOException("لم يظهر الهاتف خلال 30 ثانية. تأكد أن التابلت متصل بنقطة اتصال الهاتف وأن AutoBridge في وضع «انتظار السيارة عبر Wi-Fi».");
                    DatagramPacket packet=new DatagramPacket(bytes,bytes.length);
                    try{discovery.receive(packet);}catch(SocketTimeoutException timeout){
                        // on the phone's hotspot the Wi-Fi gateway is the phone itself: try it when no beacon arrives
                        String gateway=gateway();
                        if(gateway!=null&&answers(gateway)){host=gateway;break;}
                        note("جارٍ البحث عن AutoBridge… اتصل التابلت بنقطة اتصال الهاتف وابدأ «Hotspot on the phone» في إعدادات AutoBridge ← لاسلكي");
                        continue;
                    }
                    if("CarlifeHost".equals(new String(bytes,0,packet.getLength(),StandardCharsets.US_ASCII)))
                        host=packet.getAddress().getHostAddress();
                }
                discovery.close();
            }
            int[] ports={0,7240,8240,9240,9241,9242,9340};
            if(adbPort!=0){
                note("جارٍ الاتصال عبر ADB وتشغيل AutoBridge…");
                adb=new TabletAdb(TabletActivity.this,host,adbPort);
                if(token!=generation)return;
                String app=adb.startBridge();
                note("تم تشغيل "+app+" • جارٍ فتح القنوات…");
            }
            for(int ch=1;ch<=6;ch++){
                if(adb!=null){
                    for(int attempt=0;;attempt++){
                        if(token!=generation)return;
                        try{streams[ch]=adb.channel(ports[ch]);break;}
                        catch(Exception e){if(attempt>=40)throw new IOException("تم تشغيل خدمة الهاتف لكن تعذّر فتح القناة "+ch+". افتح AutoBridge على الهاتف وأعد المحاولة.");Thread.sleep(250);}
                    }
                    continue;
                }
                Socket socket=new Socket();
                synchronized(channels){
                    if(token!=generation){socket.close();return;}
                    channels[ch]=socket;
                }
                note("CarLife Wi-Fi • "+host+" / "+ports[ch]);
                socket.connect(new InetSocketAddress(host,ports[ch]),5000);
                socket.setTcpNoDelay(true);
            }
            BlockingQueue<RunnableFrame> frames=new ArrayBlockingQueue<>(4);
            ExecutorService readers=Executors.newFixedThreadPool(6);
            try{
                for(int ch=1;ch<=6;ch++){
                    final int channel=ch;
                    readers.submit(()->{
                        try{
                            DataInputStream input=new DataInputStream(new BufferedInputStream((adb==null?channels[channel].getInputStream():streams[channel].getInput())));
                            while(token==generation){
                                boolean cmd=channel==1||channel==6;
                                int len=cmd?input.readUnsignedShort():input.readInt();
                                if(cmd)input.readUnsignedShort();else input.readInt();
                                int type=input.readInt();
                                if(len<0||len>8*1024*1024||type>>>16!=channel)throw new IOException("Invalid channel frame");
                                byte[] body=new byte[len];input.readFully(body);
                                frames.put(()->handle(channel,type,body));
                            }
                        }catch(Exception e){
                            try{while(!readers.isShutdown() && !frames.offer(()->{throw new IOException("انقطعت قناة "+channel,e);},250,TimeUnit.MILLISECONDS)){} }
                            catch(InterruptedException ignored){Thread.currentThread().interrupt();}
                        }
                    });
                }
                handshake.begin();
                while(token==generation){
                    RunnableFrame frame=frames.poll(500,TimeUnit.MILLISECONDS);
                    if(frame!=null)frame.accept();
                }
            }finally{readers.shutdownNow();closeLink();}
        }
        String gateway(){
            try{
                android.net.wifi.WifiManager wifi=(android.net.wifi.WifiManager)getApplicationContext().getSystemService(WIFI_SERVICE);
                int g=wifi.getDhcpInfo().gateway;
                if(g==0)return null;
                return (g&255)+"."+((g>>8)&255)+"."+((g>>16)&255)+"."+((g>>>24)&255);
            }catch(Exception e){return null;}
        }
        /** AutoBridge answers a UDP "carlifehost" probe on 8999 with {"carlifehost":"carlife","status":"ready"}. */
        boolean answers(String host){
            try(DatagramSocket probe=new DatagramSocket()){
                probe.setSoTimeout(700);
                byte[] ask="carlifehost".getBytes(StandardCharsets.US_ASCII);
                probe.send(new DatagramPacket(ask,ask.length,InetAddress.getByName(host),8999));
                byte[] reply=new byte[256];
                DatagramPacket packet=new DatagramPacket(reply,reply.length);
                probe.receive(packet);
                return new String(reply,0,packet.getLength(),StandardCharsets.US_ASCII).contains("ready");
            }catch(IOException e){return false;}
        }
        void closeLink(){
            if(adb!=null)try{adb.close();}catch(Exception ignored){}
            if(discovery!=null)discovery.close();
            synchronized(channels){for(Socket socket:channels)if(socket!=null)try{socket.close();}catch(IOException ignored){}}
            if(conn!=null)conn.close();
            try{if(listener!=null)listener.close();}catch(IOException ignored){}
            try{if(peer!=null)peer.close();}catch(IOException ignored){}
        }
        ScheduledExecutorService heartbeat;
        void startHeartbeat(){
            heartbeat=Executors.newSingleThreadScheduledExecutor();
            heartbeat.scheduleWithFixedDelay(()->{
                if(token!=generation)return;
                try{write(ByteBuffer.allocate(20).putInt(2).putInt(12).putInt(0).putInt(0).putInt(0x20002).array());}
                catch(IOException e){note(e.getMessage());closeLink();}
            },1,1,TimeUnit.SECONDS);
        }
        void run() throws Exception {
            if(wifiHost!=null){runWifi();return;}
            if(device==null){
                listener=new ServerSocket();
                if(token!=generation)return;
                listener.setReuseAddress(true);
                listener.bind(new InetSocketAddress("127.0.0.1",7240),1);
                note("بانتظار AutoBridge عبر ADB على المنفذ 7240");
                peer=listener.accept();
                if(token!=generation)return;
                peer.setTcpNoDelay(true);
                receive(peer.getInputStream());return;
            }
            if(!accessory(device)){
                byte[] version=new byte[2];
                if(conn.controlTransfer(192,51,0,0,version,2,2000)!=2||version[0]==0)throw new IOException("Phone does not report AOA");
                String[] ids={"Baidu","CarLife","CarLife Tablet","1.0","","TabletHU01"};
                for(int i=0;i<ids.length;i++){byte[] bytes=(ids[i]+"\0").getBytes(StandardCharsets.UTF_8);
                    if(conn.controlTransfer(64,52,0,i,bytes,bytes.length,2000)!=bytes.length)throw new IOException("AOA identity failed");}
                if(conn.controlTransfer(64,53,0,0,null,0,2000)<0)throw new IOException("AOA start failed");
                runOnUiThread(()->{
                    if(token!=generation)return;
                    status.setText("اختر AutoBridge على الهاتف. جارٍ انتظار ملحق USB…");
                    awaitingAccessory=true;
                    accessoryDeadline=SystemClock.elapsedRealtime()+20000;
                    usbHandler.post(findAccessory);
                });return;
            }
            UsbInterface iface=device.getInterface(0);
            for(int i=0;i<iface.getEndpointCount();i++){UsbEndpoint ep=iface.getEndpoint(i);if(ep.getType()!=2)continue;if(ep.getDirection()==128)in=ep;else out=ep;}
            if(in==null||out==null||!conn.claimInterface(iface,true))throw new IOException("Accessory interface unavailable");

            InputStream source=new InputStream(){final byte[] buf=new byte[16384];int pos,end;
                public int read() throws IOException{byte[] b=new byte[1];read(b,0,1);return b[0]&255;}
                public int read(byte[] dst,int off,int len)throws IOException{if(pos==end){pos=0;end=0;
                    // a zero-length packet ends a transfer whose size is a multiple of the USB packet size: not a disconnect
                    for(int empty=0;end==0;empty++){
                        if(token!=generation)throw new EOFException("Session closed");
                        end=conn.bulkTransfer(in,buf,buf.length,0);
                        if(end<0)throw new EOFException("انقطع اتصال USB بالهاتف. تحقق من الكابل وأعد الاتصال.");
                        if(empty>1000)throw new EOFException("الهاتف لا يرسل بيانات عبر USB. افتح AutoBridge وأعد الاتصال.");
                    }}
                    int count=Math.min(len,end-pos);System.arraycopy(buf,pos,dst,off,count);pos+=count;return count;}};
            receive(source);
        }
        void receive(InputStream source)throws Exception{
            handshake.begin();note("بانتظار رد AutoBridge");
            DataInputStream data=new DataInputStream(source);
            StreamFrames frames=new StreamFrames();
            while(token==generation)frames.next(data,this::handle);
        }
        void handle(int ch,int type,byte[] body)throws Exception{
                if(ch==1){
                    handshake.accept(type,body);
                    if(handshake.width()>0 && (w!=handshake.width()||h!=handshake.height())){
                        w=handshake.width();h=handshake.height();
                        runOnUiThread(()->{if(current==this){width=w;height=h;fit();}});
                    }
                    if(handshake.started()&&!ready){
                        ready=true;startHeartbeat();note("تمت المصافحة والمصادقة • بانتظار أول إطار");
                    }
                }
                if(ch==2&&type==0x20001&&ready)video(body);
                if(ch==3||ch==4)audio(ch,type,body);
        }
        int[] fields(byte[] body) throws IOException {int[] vals=new int[8];ByteBuffer b=ByteBuffer.wrap(body);while(b.hasRemaining()){int tag=varint(b);if((tag&7)!=0)break;int value=varint(b);if(tag>>>3<vals.length)vals[tag>>>3]=value;}return vals;}
        int varint(ByteBuffer b)throws IOException{int v=0;for(int i=0;i<35&&b.hasRemaining();i+=7){int n=b.get()&255;v|=(n&127)<<i;if(n<128)return v;}throw new IOException("Invalid integer");}
        void audio(int ch,int type,byte[] b)throws Exception{int code=type&65535;
            if(code==1){int[] f=fields(b);int rate=f[1];if(rate<8000||rate>192000)return;
                int mask=f[2]==1?4:12;int min=AudioTrack.getMinBufferSize(rate,mask,2);if(min<=0)return;
                if(tracks[ch]!=null)tracks[ch].release();tracks[ch]=new AudioTrack(3,rate,mask,2,min*2,AudioTrack.MODE_STREAM);tracks[ch].play();}
            else if(code==(ch==3?6:3)&&tracks[ch]!=null)tracks[ch].write(b,0,b.length);}
        void video(byte[] bytes)throws Exception{if(decoder==null){decoder=MediaCodec.createDecoderByType("video/avc");
            MediaFormat fmt=MediaFormat.createVideoFormat("video/avc",w,h);fmt.setInteger(MediaFormat.KEY_MAX_INPUT_SIZE,2*1024*1024);
            decoder.configure(fmt,screen.getHolder().getSurface(),null,0);decoder.setOnFrameRenderedListener((codec,pts,time)->{
                if(current==this && welcome.getVisibility()==View.VISIBLE){
                    String link=adbPort!=0?"ADB Wi-Fi":wifiHost!=null?"Wi-Fi":"USB";
                    status.setText(link+"  •  "+w+" × "+h+"  •  عرض الفيديو");
                    cockpit(true);

                }
            },new Handler(Looper.getMainLooper()));
            decoder.start();note("تم استلام الفيديو، بانتظار عرض أول إطار");}
            drain();int i=decoder.dequeueInputBuffer(20000);if(i>=0){ByteBuffer buf=decoder.getInputBuffer(i);buf.clear();if(bytes.length>buf.remaining())throw new IOException("H.264 access unit exceeds decoder capacity");buf.put(bytes);decoder.queueInputBuffer(i,0,bytes.length,System.nanoTime()/1000,0);}drain();}
        void drain(){MediaCodec.BufferInfo info=new MediaCodec.BufferInfo();int i;while((i=decoder.dequeueOutputBuffer(info,0))>=0)decoder.releaseOutputBuffer(i,true);}
        void asset(String name)throws Exception{try(BufferedReader r=new BufferedReader(new InputStreamReader(getAssets().open(name+".hex")))){String hex=r.readLine();byte[] b=new byte[hex.length()/2];for(int i=0;i<b.length;i++)b[i]=(byte)Integer.parseInt(hex.substring(i*2,i*2+2),16);write(b);}}
        void message(int ch,int type,int... values)throws IOException{ByteArrayOutputStream body=new ByteArrayOutputStream();for(int i=0;i<values.length;i++){body.write((i+1)*8);int v=values[i];while(v>=128){body.write(v|128);v>>>=7;}body.write(v);}
            int n=body.size();write(ByteBuffer.allocate(16+n).putInt(ch).putInt(8+n).putShort((short)n).putShort((short)0).putInt(type).put(body.toByteArray()).array());}
        synchronized void write(byte[] b)throws IOException{if(wifiHost!=null){
                ByteBuffer packet=ByteBuffer.wrap(b);
                while(packet.hasRemaining()){
                    int channel=packet.getInt(),count=packet.getInt();
                    if(adb==null)channels[channel].getOutputStream().write(b,packet.position(),count);
                    else{streams[channel].getOutput().write(b,packet.position(),count);streams[channel].getOutput().flush();}
                    packet.position(packet.position()+count);
                }
                return;
            }if(peer!=null){peer.getOutputStream().write(b);return;}ByteBuffer records=ByteBuffer.wrap(b);
            while(records.hasRemaining()){
                int offset=records.position();
                int size=records.getInt(offset+4);
                usbWrite(b,offset,8);
                usbWrite(b,offset+8,size);
                records.position(offset+8+size);
            }}
        void usbWrite(byte[] bytes,int offset,int size)throws IOException{
            while(size>0){
                int sent=conn.bulkTransfer(out,bytes,offset,Math.min(16384,size),2000);
                if(sent<=0)throw new IOException("USB write failed");
                offset+=sent;size-=sent;
            }
        }
        void release(){if(heartbeat!=null)heartbeat.shutdownNow();ready=false;closeLink();if(decoder!=null)decoder.release();for(AudioTrack t:tracks)if(t!=null)t.release();}
    }
}
