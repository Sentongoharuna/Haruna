package com.sentongoharuna.callserver;
import android.app.*;
import android.content.*;
import android.content.res.ColorStateList;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.net.*;
import java.util.*;
import com.sentongoharuna.du.Device75;

/** The device is the host. Internet routing and media relay configuration are separate decisions. */
public final class ServerActivity extends Activity {
    private static final int BG=0xff08131f,PANEL=0xff102031,BORDER=0xff253e51,INK=0xffeef6ff,
        MINT=0xff68e3c6,FAINT=0xffa7bed2,BLUE=0xff96c9ff,RED=0xffffabab;
    private final Handler main=new Handler(Looper.getMainLooper());
    private LinearLayout body,area;
    private TextView health,sub,stats;
    private View network;
    private final class Signal extends View{
        private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
        Signal(){super(ServerActivity.this);setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);}
        @Override protected void onDraw(Canvas c){
            float d=getResources().getDisplayMetrics().density;c.scale(d,d);
            float mid=getWidth()/d/2f;
            p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(1.4f);p.setColor(0xff32616b);
            c.drawCircle(mid,24,20,p);c.drawCircle(mid,24,15,p);
            for(int i=0;i<4;i++){
                float x=mid+(i<2?-1:1)*(i%2==0?49:75), y=i%2==0?12:35;
                p.setColor(0xff42717a);c.drawLine(mid,24,x,y,p);
                p.setColor(CallServerService.connected>i?MINT:BLUE);c.drawCircle(x,y,4,p);
            }
            p.setStyle(Paint.Style.FILL);p.setColor(CallServerService.running?MINT:FAINT);
            for(int i=-1;i<=1;i++)c.drawRoundRect(mid-9,22+i*6,mid+9,26+i*6,2,2,p);
        }
    }
    private int page=0;
    private boolean shownRunning;
    private final Runnable tick=new Runnable(){public void run(){
        boolean up=CallServerService.running;
        if(up!=shownRunning && page!=2){render();return;}
        if(watching89&&!checking&&SystemClock.elapsedRealtime()-last89>=60000)query89(false);
        if(network!=null)network.invalidate();
        health.setText(up?"●   Host online":CallServerService.starting?"Starting encrypted host…":"Host stopped");
        health.setTextColor(up?MINT:INK);
        sub.setText(up?(CallServerService.routed?"Internet route":"Local network")+"   ·   "+CallServerService.endpoint+"   ·   8765":
            CallServerService.error.isEmpty()?"Saved accounts remain on this device":CallServerService.error);
        CallServerService.Relay relay=CallServerService.relay;
        stats.setText((up && relay!=null?relay.total77():0)+" enrolled     •     "+CallServerService.connected+
            " active     •     "+(up && relay!=null?relay.videoCount():0)+" video clients\n"+(up && relay!=null?relay.groupCount():0)+" rooms  ·  "+(up && relay!=null?relay.planCount():0)+" scheduled  ·  "+(CallServerService.turnUrl.isEmpty()?"Relay off":"Relay configured"));
        if(area!=null && page==0){
            TextView info=area.findViewWithTag("delivery82");
            if(info!=null && relay!=null){
                int n=relay.pending82();
                info.setText((n==0?"✓   Meeting updates delivered":"↻   "+n+" updates awaiting delivery")+"\n"+relay.activity83());
            }
        }
        if(area!=null && page==2){
            TextView s=area.findViewWithTag("receiver77");if(s!=null)s.setText(WakeService.state);
        }
        main.postDelayed(this,1200);
    }};
    private int dp(int n){return (int)(n*getResources().getDisplayMetrics().density+.5f);}
    private GradientDrawable plate(int colour,int stroke,int radius){
        GradientDrawable d=new GradientDrawable();d.setColor(colour);d.setCornerRadius(dp(radius));
        if(stroke!=0){
            if(!getSharedPreferences("style93",0).getBoolean("classic",false)){
                d.setOrientation(GradientDrawable.Orientation.TL_BR);
                d.setColors(new int[]{0xff243c4e,colour,0xff101c28,0xff173243});
                d.setCornerRadius(dp(Math.max(radius,19)));
            }
            d.setStroke(dp(1),stroke);
        }
        return d;
    }
    private LinearLayout box(boolean row){
        LinearLayout v=new LinearLayout(this);v.setOrientation(row?LinearLayout.HORIZONTAL:LinearLayout.VERTICAL);return v;
    }
    private void add(LinearLayout parent,View v,int height,int margin){
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,height<0?height:dp(height));
        p.setMargins(0,0,0,dp(margin));parent.addView(v,p);
    }
    private TextView text(String value,int size,int ink,boolean heavy){
        TextView v=new TextView(this);v.setText(value);v.setTextSize(size);v.setTextColor(ink);
        if(heavy)v.setTypeface(Typeface.create("sans-serif-medium",0));
        v.setIncludeFontPadding(false);v.setLineSpacing(dp(3),1f);v.setGravity(Gravity.CENTER_VERTICAL);return v;
    }
    private TextView key(String t,boolean on,Runnable action){
        TextView v=text(t,15,on?BG:MINT,true);v.setGravity(Gravity.CENTER);v.setMinHeight(dp(48));
        v.setBackground(plate(on?MINT:PANEL,on?0:0xff375468,28));v.setPadding(dp(5),dp(8),dp(5),dp(8));
        v.setOnTouchListener((btn,event)->{
            if(event.getActionMasked()!=MotionEvent.ACTION_MOVE){
                float scale=event.getActionMasked()==MotionEvent.ACTION_DOWN?.96f:1f;
                btn.animate().scaleX(scale).scaleY(scale).setDuration(110).start();
            }return false;});
        v.setFocusable(true);v.setOnClickListener(x->{x.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);action.run();});return v;
    }
    private void note(String label){add(area,text(label,14,FAINT,false),-2,14);}
    private void heading(String t){add(area,text(t,20,INK,true),-2,9);}
    private void action(String label,boolean on,Runnable r){add(area,key(label,on,r),-2,9);}
    private void say(String value){Toast.makeText(this,value,Toast.LENGTH_LONG).show();}
    private EditText field(String label,boolean secret){
        EditText v=new EditText(this);v.setHint(label);v.setHintTextColor(FAINT);v.setTextColor(INK);
        v.setBackground(plate(PANEL,BORDER,13));v.setTextSize(16);v.setPadding(dp(14),dp(7),dp(14),dp(7));
        v.setSingleLine();v.setSaveEnabled(false);
        if(secret){v.setInputType(129);v.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO);}
        add(area,v,51,11);return v;
    }
    private void secure(AlertDialog.Builder b){
        AlertDialog d=b.create();d.getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);d.show();
    }
    @Override public void onCreate(Bundle state){
        super.onCreate(state);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        if(state!=null)page=state.getInt("page",0);
        ScrollView scroll=new ScrollView(this);scroll.setBackgroundColor(BG);body=box(false);
        scroll.setOnApplyWindowInsetsListener((v,in)->{
            int x=dp(getResources().getConfiguration().screenWidthDp>=630?44:17);
            v.setPadding(in.getSystemWindowInsetLeft()+x,in.getSystemWindowInsetTop()+dp(14),in.getSystemWindowInsetRight()+x,in.getSystemWindowInsetBottom()+dp(17));
            return in;
        });
        scroll.addView(body);setContentView(scroll);render();
    }
    @Override public void onSaveInstanceState(Bundle b){super.onSaveInstanceState(b);b.putInt("page",page);}
    @Override public void onResume(){super.onResume();main.removeCallbacks(tick);main.post(tick);}
    @Override public void onPause(){main.removeCallbacks(tick);super.onPause();}
    private String localAddress(){
        try{
            for(NetworkInterface n:Collections.list(NetworkInterface.getNetworkInterfaces())){
                if(!n.isUp() || n.isLoopback())continue;
                for(InetAddress a:Collections.list(n.getInetAddresses()))
                    if(a instanceof Inet4Address && a.isSiteLocalAddress())return a.getHostAddress();
            }
        }catch(Exception ignored){}
        return "";
    }
    private void render(){
        body.removeAllViews();
        android.content.SharedPreferences style93=getSharedPreferences("style93",0);
        boolean classic=style93.getBoolean("classic",false);
        add(body,key(classic?"Use Liquid Glass":"Use Classic",false,()->{
            style93.edit().putBoolean("classic",!classic).apply();
            render();
        }),-2,6);
        TextView small=text("DU   /   CALL SERVICES    6.3.2",12,MINT,true);small.setLetterSpacing(.09f);
        small.setGravity(Gravity.CENTER);small.setBackground(plate(0xff0d2537,0xff365971,26));
        small.setText("◉    DU    /    CALL SERVICES    6.3.2     •    CLOUD");
        small.setOnClickListener(v->checkCloud());small.setContentDescription("Check DU Cloud");add(body,small,48,5);
        LinearLayout brand=box(true);
        brand.addView(text("DU Call Server",27,INK,true),new LinearLayout.LayoutParams(0,dp(50),1));
        TextView guide=key("?",false,()->secure(new AlertDialog.Builder(this).setTitle("Live Coach  /  Host")
          .setMessage("Calling with DU numbers? Open Camera 93 on both phones, then turn on incoming alerts. The private host is optional.\n\nHost starts your own group. Devices lets you review and remove members. Receiver watches for invitations to your private group.\n\nUse Check DU Cloud to see whether backup routes and push delivery are configured. For scheduled calls, open the Island in Camera 93, then Meetings. Set a time zone and link the calendar. Use People to appoint moderators. Open Room for agenda timing and consent, then Reports for PDF or Excel.")
          .setPositiveButton("Check DU Cloud",(d,w)->checkCloud()).setNegativeButton("Close",null)));
        guide.setContentDescription("Live Coach for the private host");
        brand.addView(guide,new LinearLayout.LayoutParams(dp(50),dp(48)));add(body,brand,54,6);
        add(body,text("Private host   /   8 seats including the host\nFor internet calls and messages, use Camera 93 on each phone. No SIM or private host required.",14,INK,false),-2,14);
        LinearLayout card=box(false);card.setBackground(plate(0xff102b35,0xff285453,22));
        card.setPadding(dp(17),dp(16),dp(17),dp(14));
        health=text("",20,MINT,true);sub=text("",14,INK,false);stats=text("",14,BLUE,false);
        network=new Signal();add(card,network,48,8);
        health.setGravity(Gravity.CENTER);sub.setGravity(Gravity.CENTER);stats.setGravity(Gravity.CENTER);
        add(card,health,-2,6);add(card,sub,-2,13);add(card,stats,-2,0);add(body,card,-2,14);
        cloud89=text("",14,BLUE,true);cloud89.setGravity(Gravity.CENTER);cloud89.setPadding(dp(8),dp(10),dp(8),dp(10));
        cloud89.setBackground(plate(0xff0e2130,BORDER,22));cloud89.setOnClickListener(v->checkCloud());cloud89.setMinHeight(dp(48));
        watch89=key("",false,()->{watching89=!watching89;draw89();if(watching89)query89(false);});
        add(body,cloud89,-2,6);add(body,watch89,-2,12);draw89();
        LinearLayout tabs=box(true);
        String[] labels={"Host","Devices","Receiver"};
        for(int i=0;i<3;i++){
            int index=i;TextView k=key(labels[i],i==page,()->{page=index;render();});
            k.setTag("server77_"+i);LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,dp(48),1f);
            if(i<2)p.rightMargin=dp(7);tabs.addView(k,p);
        }
        add(body,tabs,-2,16);
        area=box(false);add(body,area,-2,2);
        add(body,key("Check DU Cloud   •   Internet services",false,this::checkCloud),-2,10);
        add(body,key("Open Camera 93",false,()->{
            Intent jump=getPackageManager().getLaunchIntentForPackage("com.sentongoharuna.pulse.camera90");
            if(jump!=null)startActivity(jump);else say("Install Camera 93 on this phone first");
        }),-2,9);
        shownRunning=CallServerService.running;
        if(page==0)host();else if(page==1)devices();else receiver();
        main.removeCallbacks(tick);main.post(tick);
    }
    private void start(String ip,boolean remote){
        if(!Device75.address(ip)){say(remote?"Enter a DNS name, IPv4 or bracketed IPv6 address":"Connect to Wi-Fi or a hotspot");return;}
        if(CallServerService.running || CallServerService.starting){say("Stop this host before changing its address");return;}
        if(remote)getSharedPreferences("display",0).edit().putString("address",ip).apply();
        startForegroundService(new Intent(this,CallServerService.class).setAction(CallServerService.START)
            .putExtra("internet",remote).putExtra("address",ip));
        main.postDelayed(this::render,1400);
    }
    private boolean checking,watching89;
    private TextView cloud89,watch89;
    private long last89;
    private int lastRoutes89=-1;
    private boolean online89=false;
    private final ArrayDeque<String> history89=new ArrayDeque<>();
    private void draw89(){
        if(cloud89==null)return;
        cloud89.setText(history89.isEmpty()?"DU Cloud  /  Tap to test routes and alerts":String.join("\n",history89));
        watch89.setText(watching89?"Monitoring every minute   ·   Stop":"Monitor while this page is open");
    }
    private boolean lastWake90;
    private void check89(boolean success,int routes,boolean wake,long ms){
        boolean drop=online89&&(!success||routes<lastRoutes89||(lastWake90&&!wake));
        lastWake90=success&&wake;
        String line=android.text.format.DateFormat.getTimeFormat(this).format(new Date())+"   "+(success?ms+" ms   ·   "+routes+"/3 routes   ·   "+(wake?"Push configured":"Push unavailable"):"Service unavailable");
        history89.addFirst(line);
        if(history89.size()>4)history89.removeLast();
        if(drop&&watching89){cloud89.announceForAccessibility("DU service or relay configuration has changed");say("DU network change. Check your routes.");}
        cloud89.setTextColor(!success||drop?RED:BLUE);
        online89=success;lastRoutes89=routes;
        draw89();
    }
    private void query89(boolean interactive){

        if(checking)return;
        checking=true;last89=SystemClock.elapsedRealtime();if(interactive)say("Checking the public service…");
        new Thread(()->{
            long begin=SystemClock.elapsedRealtime();
            String status="No response. Check your data connection and try again.";
            org.json.JSONObject sample=null;
            HttpURLConnection c=null;
            try{
                c=(HttpURLConnection)new URL("https://du-call-network.haruna52.chatgpt.site/health").openConnection();
                c.setConnectTimeout(7000);c.setReadTimeout(9000);c.setInstanceFollowRedirects(false);c.setUseCaches(false);
                try(java.io.BufferedReader in=new java.io.BufferedReader(new java.io.InputStreamReader(c.getInputStream(),"UTF-8"))){
                    org.json.JSONObject r=new org.json.JSONObject(in.readLine());
                    if("DU".equals(r.getString("service"))&&r.getBoolean("ready")){
                        sample=r;
                        status="DU Cloud "+r.getString("version")+"   •   "+(SystemClock.elapsedRealtime()-begin)+" ms round trip\n\n"+
                          "Registration    Ready\nMessage relay    "+(r.optBoolean("chat86")?"Available":"Unavailable")+
                          "\nCall relay    "+(r.optBoolean("turn")?"Configured":"Direct calls only")+
                          "\nDedicated routes    "+r.optInt("relays87")+" of 3 planned"+
                          "\nMaximum file    "+r.optInt("maxMiB",64)+" MiB"+
                          "\nBackground alerts    "+(r.optBoolean("wake")?"Configured, delivery untested":"Firebase unavailable, enable the listener")+
                          "\nMeeting capacity    "+r.optInt("maxRoom")+" people\n\nA configured route still needs a test call. Lock the receiving phone and check for sound, then switch networks and listen in both directions.";}
                }
            }catch(Exception ignored){}finally{if(c!=null)c.disconnect();}
            final org.json.JSONObject measurement=sample;
            String report=status;
            main.post(()->{checking=false;if(isFinishing()||isDestroyed())return;
                check89(measurement!=null,measurement==null?0:measurement.optInt("relays87"),measurement!=null&&measurement.optBoolean("wake"),SystemClock.elapsedRealtime()-begin);
                if(interactive)secure(new AlertDialog.Builder(this).setTitle("Connection check").setMessage(report).setPositiveButton("Done",null));});
        },"DU service check").start();
    }
    private void checkCloud(){query89(true);}
    private void host(){
        heading("Connection");
        if(!CallServerService.running){
            String ip=localAddress();
            note("For nearby phones, use the same Wi-Fi or hotspot.");
            action(ip.isEmpty()?"Start local host":"Start local host   ·   "+ip,true,()->start(localAddress(),false));
            heading("Internet route");
            note("Enter an address other phones can reach on TCP port 8765. A private address needs a working VPN or network route.");
            EditText e=field("Host name or reachable address",false);e.setText(getSharedPreferences("display",0).getString("address",""));
            action("Start internet host",false,()->secure(new AlertDialog.Builder(this).setTitle("Allow routed connections?")
                .setMessage("The server will listen on all interfaces. Only enrolled devices can sign in. Test from a different network before relying on it.")
                .setNegativeButton("Cancel",null).setPositiveButton("Start",(d,k)->start(e.getText().toString().trim().toLowerCase(Locale.ROOT),true))));
        }else{
            note("Up to eight seats. Hosts manage entry and speaking order. Membership changes stop captions and sharing.");
            heading("Meeting activity");
            note("Shared files are encrypted on this host. Private minutes and reports remain on each phone.");
            TextView recovery=text("",15,MINT,true);recovery.setTag("delivery82");
            recovery.setBackground(plate(0xff102b35,0xff285453,14));recovery.setPadding(dp(14),dp(12),dp(14),dp(12));
            add(area,recovery,-2,14);
            action("Manage devices",true,()->{page=1;render();});
            action("Stop host",false,()->secure(new AlertDialog.Builder(this).setTitle("Stop accepting calls?")
                .setMessage("Current signalling sessions will close. Direct media may continue.")
                .setNegativeButton("Keep running",null).setPositiveButton("Stop",(d,k)->{
                    stopService(new Intent(this,CallServerService.class));main.postDelayed(this::render,600);
                })));
            heading("Media relay");
            note("Where a direct connection fails, use a compatible TURN provider. Credentials last ten minutes. The host secret is cleared on stop.");
            action("Configure TURN",false,this::turn);
            if(!CallServerService.turnUrl.isEmpty())action("Disable relay",false,()->{CallServerService.turnUrl="";CallServerService.turnSecret="";render();});
        }
        heading("Activity");
        note("Purpose reports   "+CallServerService.reports+"     ·     "+WakeService.state);
        if(!CallServerService.error.isEmpty())note(CallServerService.error);
    }
    private void turn(){
        LinearLayout layout=box(false);
        EditText uri=new EditText(this);uri.setHint("turns:host:5349");uri.setSingleLine();layout.addView(uri);
        EditText secret=new EditText(this);secret.setHint("TURN REST secret");secret.setSingleLine();secret.setInputType(129);
        secret.setSaveEnabled(false);secret.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO);layout.addView(secret);
        secure(new AlertDialog.Builder(this).setTitle("Session relay").setView(layout).setNegativeButton("Cancel",null)
            .setPositiveButton("Use relay",(d,k)->{try{
                String u=uri.getText().toString().trim(),s=secret.getText().toString();secret.setText("");
                if(!CallServerService.running || Rooms75.turn(u,s,"test",System.currentTimeMillis())==null){say("Check the TLS address and secret");return;}
                CallServerService.turnSecret=s;CallServerService.turnUrl=u;say("Reconnect phones to refresh relay settings");render();
            }catch(Exception ex){say("Check relay settings");}}));
    }
    private void display(String code){
        if(code.isEmpty()){say("Check the handle, device status and invitation limit");return;}
        try{
            int n=560;
            com.google.zxing.common.BitMatrix bits=new com.google.zxing.qrcode.QRCodeWriter().encode(code,com.google.zxing.BarcodeFormat.QR_CODE,n,n);
            Bitmap bmp=Bitmap.createBitmap(n,n,Bitmap.Config.ARGB_8888);int[] pixels=new int[n*n];
            for(int y=0;y<n;y++)for(int x=0;x<n;x++)pixels[y*n+x]=bits.get(x,y)?Color.BLACK:Color.WHITE;
            bmp.setPixels(pixels,0,n,0,0,n,n);
            ImageView image=new ImageView(this);image.setImageBitmap(bmp);image.setAdjustViewBounds(true);
            secure(new AlertDialog.Builder(this).setTitle(code.split("[|]").length==5?"Private invitation · 5 minutes":"Address update · same device")
                .setMessage("Scan on the intended device only.").setView(image).setNegativeButton("Close",null)
                .setPositiveButton("Copy code",(d,w)->{
                    ClipData clip=ClipData.newPlainText("DU invitation",code);
                    if(Build.VERSION.SDK_INT>=33){PersistableBundle data=new PersistableBundle();
                        data.putBoolean("android.content.extra.IS_SENSITIVE",true);clip.getDescription().setExtras(data);}
                    getSystemService(ClipboardManager.class).setPrimaryClip(clip);
                }));
        }catch(Exception e){say("Could not create the invitation");}
    }
    private void devices(){
        heading("Account access");
        CallServerService.Relay relay=CallServerService.relay;
        if(!CallServerService.running || relay==null){note("Start the host to manage registered devices.");return;}
        EditText handle=field("Account handle",false);
        action("Issue a private invitation",true,()->{
            String user=handle.getText().toString().trim();
            if(!user.matches("[a-zA-Z0-9_.-]{3,48}")){say("Use 3–48 letters, digits, dot, dash or underscore");return;}
            secure(new AlertDialog.Builder(this).setTitle("Access for @"+user)
                .setItems(new String[]{"New primary phone","Notification receiver","Business issuer · trusted by this host"},(d,k)->{
                    if(k==1 && relay.access("phone/"+user).isEmpty()){say("Sign in with the phone first");return;}
                    String code=relay.invite(user,k==1?"wake":"phone",k==2);render();display(code);
                }));
        });
        Map<String,String> rows=relay.enrolments();
        heading("Enrolled and pending   ·   "+rows.size());
        for(Map.Entry<String,String> item:rows.entrySet()){
            String id=item.getKey(),user=id.substring(id.indexOf('/')+1);
            TextView k=key(item.getValue(),false,()->{
                boolean primary=relay.primary77(user)&&id.startsWith("phone/");
                String[] options=primary?new String[]{"Refresh address","Link another device","Recover lost phone","Revoke account and devices"}:
                    new String[]{"Refresh address","Revoke this device"};
                secure(new AlertDialog.Builder(this).setTitle(id).setItems(options,(d,index)->{
                    if(index==0){display(relay.access(id));return;}
                    if(primary && index==1){display(relay.linked(user,"Linked phone"));render();return;}
                    boolean recovery=primary && index==2;
                    secure(new AlertDialog.Builder(this).setTitle(recovery?"Replace the primary phone?":"Revoke access?")
                        .setMessage(primary?"All devices and receivers for this account will lose access. Verify the owner first.":"This registration will be removed.")
                        .setNegativeButton("Cancel",null).setPositiveButton("Confirm",(dialog,i)->{
                            if(recovery)display(relay.recovery(user));else relay.revoke(id);render();
                        }));
                }));
            });k.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);k.setPadding(dp(15),dp(13),dp(12),dp(13));add(area,k,-2,9);
        }
        action("Refresh list",false,this::render);
    }
    private void receiver(){
        heading("Calls while Camera is closed");
        TextView st=text(WakeService.state,17,MINT,true);st.setTag("receiver77");add(area,st,-2,12);
        note("For calls and schedule changes, paste a notification receiver invitation for your Camera 93 account. Keep this service connected.");
        EditText code=field("Receiver invitation",true);
        action("Start call alerts",true,()->{
            if(Build.VERSION.SDK_INT>=33 && checkSelfPermission("android.permission.POST_NOTIFICATIONS")!=0){
                requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"},77);return;
            }
            startForegroundService(new Intent(this,WakeService.class).putExtra("code",code.getText().toString().trim()));code.setText("");
        });
        action("Stop alerts",false,()->stopService(new Intent(this,WakeService.class)));
        if(Build.VERSION.SDK_INT>=34){
            boolean allowed=getSystemService(NotificationManager.class).canUseFullScreenIntent();
            action("Lock screen   ·   "+(allowed?"Allowed":"Review permission"),false,()->{
                try{startActivity(new Intent("android.settings.MANAGE_APP_USE_FULL_SCREEN_INTENT",android.net.Uri.parse("package:"+getPackageName())));}
                catch(Exception e){say("Review full-screen alerts in Android settings");}
            });
        }
        note("Without full-screen access, check notifications. Force-stopping this companion stops alerts. A blank invitation reuses a previously approved registration.");
        action("Forget this receiver",false,()->{stopService(new Intent(this,WakeService.class));getSharedPreferences("wake",0).edit().clear().apply();});
    }
}
