import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;

/** Rebuild static launcher resources with java -Djava.awt.headless=true ci/WidgetPreviews.java.
 * No photos, traffic logs, account data or feed requests are used. */
class WidgetPreviews {
    static String[] previews={
        "people104widget|Favourites|Amina   ·   DU|Audio|Moses   ·   SIM|Call|Joy   ·   DU|Video|Daniel   ·   DU|Chat",
        "inbox104widget|Messages|Alex   ·   2 unread|Reply|Sarah   ·   1 unread|Reply|Chris   ·   Sent|Chat|Files and transfers|Open",
        "clock104widget|World clock|10:42   Local|Kampala|08:42   London|Zones|24°C   ·   Partly cloudy|Weather|Wind   9 km/h|Calendar",
        "camera104widget|Camera|MAIN   ·   Photo and video|Open|LIVE   ·   Production|Open|TIKTOK   ·   Short video|Open|STATUS   ·   Quick story|Open",
        "shoot104widget|Production|Shot list   ·   7 of 12|Planner|Scene 03   ·   Take 2|Review|28.6 GB free|Storage|≈ 48 min available|Plan",
        "health104widget|Device health|Battery   ·   84%|Power|Wi-Fi   ·   Online|Network|36.2 GB free|Storage|≈ 62 min available|Plan",
        "today104widget|Today|Kampala   ·   24°C|Calendar|Morning news briefing|News|Calls|Messages|Main camera|Shots",
        "internet104widget|Internet|Wi-Fi   ·   Online|Live|↓   72.0 Mbps   ·   Est.|Down|↑   20.0 Mbps   ·   Est.|Up|Signal   ·   −56 dBm|Settings",
        "stack104widget|Smart stack|Kampala   ·   25°C|Weather|East Africa headlines|News|Recent calls|Messages|Camera shortcuts|Open",
        "dialwidget103|DU Phone",
        "alertbeacon103|Alert Beacon|Regional alerts|2 flagged reports on the morning watch list",
        "livecounters103|Live Counters|Feed totals|124 saved items across 5 sources",
        "localwatch103|Local Watch|Uganda   /   Local|Kampala community briefing and local updates",
        "breakingwire103|Breaking Wire|Latest headlines|Top stories from around the world",
        "airseatracker103|Air & Sea Tracker|Transport reports|Port activity and international flight news",
        "hazardsweather103|Hazards & Weather|Regional hazards|Weather bulletins and earthquake reports",
        "mediawatch103|Media Watch|Newsroom|Reports from the latest media briefing",
        "worldpulse103|World Pulse|International|Global headlines and regional updates",
        "orbitwatch103|Orbit Watch|Global reports|Browse news across the world map",
        "sourcematrix103|Source Matrix|Feed health|4 of 5 sources updated   ·   18 stories",
        "monitorstories103|Monitor Stories|Public reports|Read stories from your Monitor server",
        "localnews103|Local News|East Africa|Community projects in the latest bulletin",
        "commandcentre103|Command Centre|10:42 local   /   07:42 UTC|5 feeds   ·   Morning operations briefing",
        "deskwidget86|Calls & messages|DU log   ·   12 calls|Recent|Favourite people|Video|Messages|Chat|Phone tools|Open",
        "monitorwidget58|Field monitor|Main   ·   Video|Ready|Battery   ·   84%|Power|28.6 GB free|Budget|Scene 04   ·   Take 2|Log",
        "modewidget|Mode monitor|Main camera|Open|Video   ·   4K|Mode|Preview|Live|Camera tools|Settings",
        "photodeskwidget|Photo desk|Main   ·   Portrait|Photo|Focus   ·   Auto|Camera|Review photographs|Open",
        "camerashortcutswidget|Camera shortcuts|Main camera|Open|Live production|Live|Interview tools|Audio",
        "recordingbudgetwidget|Recording budget|42.8 GB free|Storage|4K   ·   60 Mbps|Plan|≈ 90 min available|Budget",
        "shootreadinesswidget|Shoot readiness|Camera and audio|Check|Battery   ·   84%|Power|Production checklist|Review",
        "nextshotwidget|Next shot|Scene 02   ·   Take 3|Plan|Wide establishing shot|Next|Run sheet|Open"
    };
    static Graphics2D g;
    static Color white=new Color(0xeaf4ff),mint=new Color(0x59f5ba),ink=new Color(0x091523),dim=new Color(0xacc0d9),tint;
    static void label(String s,int x,int y,int n,Color c,int max,int align){
        Font f=new Font("DejaVu Sans",Font.BOLD,n);
        while(g.getFontMetrics(f).stringWidth(s)>max && n>9)f=f.deriveFont((float)--n);
        g.setFont(f);g.setColor(c);
        g.drawString(s,x-g.getFontMetrics().stringWidth(s)*align/2,y+(g.getFontMetrics().getAscent()-g.getFontMetrics().getDescent())/2);
    }
    static void box(int x,int y,int w,int h,Color c){
        g.setColor(c);g.fillRoundRect(x,y,w,h,16,16);
    }
    static void draw(String entry,int k)throws Exception{
        String[] a=entry.split("\\|");
        int h=k==9?415:(k>=10&&k<=22)?193:k>=26?168:246;
        BufferedImage image=new BufferedImage(720,h*2,BufferedImage.TYPE_INT_ARGB);
        g=image.createGraphics();g.scale(2,2);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        tint=k==10?new Color(0xff737e):k==19?new Color(0xffbe56):mint;
        g.setPaint(new GradientPaint(0,0,new Color(0x123841),315,h,ink));g.fillRoundRect(2,2,356,h-4,42,42);
        for(int i=6;i>=1;i--){
            g.setColor(new Color(tint.getRed(),tint.getGreen(),tint.getBlue(),i==1?226:18));
            g.setStroke(new BasicStroke(i*1.5f));g.drawRoundRect(3,3,354,h-6,42,42);
            g.fillOval(333-(5+i),24-(5+i),10+i*2,10+i*2);
        }
        label((k==9?"":"DU  ")+a[1],16,23,17,white,224,0);
        label("PREVIEW",311,23,11,dim,66,2);
        label(k==10?"ALERT":k==19?"PARTIAL":"ONLINE",16,48,11,tint,90,0);
        label("Wi-Fi     ·     −56 dBm     ·     10:42",342,48,11,dim,212,2);
        g.setStroke(new BasicStroke(1));g.setColor(new Color(0x274050));g.drawLine(16,61,344,61);
        if(k==9){
            label("Recents       Contacts       Tools",180,79,15,white,305,1);
            String[] keys={"Redial","Speed","SIM","Actions","1","2  ABC","3  DEF","4  GHI","5  JKL","6  MNO","7  PQRS","8  TUV","9  WXYZ","*","0","#","Clear","Dial   ›","Pinned"};
            for(int j=0;j<keys.length;j++){
                int i=j<4?j:j-4,cols=j<4?4:3,w=330/cols,x=15+i%cols*w,y=j<4?99:140+i/3*53;
                box(x,y,w-4,j<4?36:48,j==17?mint:new Color(0x1b3146));
                label(keys[j],x+w/2-2,y+(j<4?18:24),j<4?12:14,j==17?ink:j<4?mint:white,w-10,1);
            }
        }else if(k>=10&&k<=22){
            label(a[2]+"    ·    10:42",17,78,12,dim,313,0);
            int offset=19;
            if(k==17||k==18||k==22){
                g.setColor(mint);g.drawOval(17,95,48,48);g.drawOval(29,95,24,48);g.drawOval(17,107,48,24);g.drawLine(17,119,65,119);offset=77;
            }
            int mid=a[3].indexOf(" ",a[3].length()/2-4);
            label(a[3].substring(0,mid),offset,107,16,white,337-offset,0);
            label(a[3].substring(mid+1),offset,129,16,white,337-offset,0);
            label("‹      1 / 8      ›",21,h-27,15,white,165,0);
            box(238,h-43,103,31,mint);label("Refresh",290,h-27,13,ink,94,1);
        }else{
            int count=(a.length-2)/2;
            for(int j=0;j<count;j++){
                int y=64+(j*2+1)*(h-93)/(2*count);
                label(a[2+2*j],18,y,14,white,231,0);
                label(a[3+2*j]+"  ›",340,y,13,tint,85,2);
            }
            label("‹            "+(k==8?"Smart stack":"Details")+"     1 / 2            ›",180,h-20,12,dim,323,1);
        }
        g.dispose();
        ImageIO.write(image,"png",new File("app/src/main/res/drawable-nodpi/preview_"+a[0]+".png"));
    }
    public static void main(String[] args)throws Exception{
        for(int i=0;i<previews.length;i++)draw(previews[i],i);
    }
}
