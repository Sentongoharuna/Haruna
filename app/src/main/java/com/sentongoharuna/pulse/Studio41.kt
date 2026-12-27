package com.sentongoharuna.pulse

import android.content.Context
import android.graphics.Bitmap
import android.os.Build
import kotlin.math.*

/** Each option belongs to one viewfinder. Copy only settings, never the URI or an in-flight take. */
internal object Studio41 {
    const val stage=47
    val titles=listOf("Light","Detail","Motion","Pro","Assist","Indoor")
    val labels=listOf(
        listOf("Track the point tapped in Scopes","Lift dim warm tones","Open local shadows","Soft highlight roll-off",
            "Bright window guard","Interior shadow balance","Daylight contrast","Amber suppression","Neutral wall balance","Blend sun and shade",
            "Backlit subject relief","Use skin brightness dial","Limit changes per second","Remember manual ISO and shutter","Lens HDR inventory",
            "Verify saved HLG10","Recording format line","Persistent fallback warning","Preview light corrections","Compare saved files"),
        listOf("Sharpen by lens focus distance","Distant building contours","Fine foliage","Woven texture","Protect skin texture",
            "Clamp bright outlines","Reduce distant haze","Road grain","Small print","Reflective sign detail",
            "Reduce noise away from motion","Blend adjacent stable frames","Fine zoom edges","Nearest lens ratio","Suppress colour fringes",
            "Near and far controls","Low light texture","Architectural lines","Construction surfaces","Live edge strength"),
        listOf("Quick focus updates","Predict a moving target","Tap to follow with AF","Fast road subjects","Recover after a brief obstruction",
            "Avoid repeated AF","Timed focus pull","Shutter advice by motion","Action shutter shortcut","Walking correction",
            "Motorcycle correction","Vehicle smoothing","Prefer supported OIS and EIS","Correct small horizon tilt","Rolling shutter correction",
            "Preserve deliberate pans","Live frame gaps","Focus confidence","Lens focus distance","Smoothness report"),
        listOf("Fold format memory","4K HLG30 check","4K HLG60 check","Full HD HLG60","HEVC delivery preference",
            "Video bitrate dial","Budget by scene","Personal colour banks","Pro Video looks","Expert Video looks",
            "Pro Photo noise quality","Expert Photo aberration control","Slow motion target","Timed hyperlapse","Copy audio gain",
            "Wind rumble filter","Thermal trend","Long take reserve","Quick clip analysis","Keep recent diagnostics"),
        listOf("Recommend a look","Exposure advice","Neutral surface colour check","Edge strength trend","Island recording budget",
            "Peak hold waveform","Skin-specific dial travel","Press and turn response","Adjust dial haptics","Interview target sweep",
            "Interview graph time grid","Filter duplicate detections","Site GPS accuracy limit","Index saved takes","Tool field notes",
            "Independent camera banks","Reflow on unfolding","Prewarm camera on launch","Back up camera profiles","Home to Review history"),
        listOf("Best available HLG at 30 fps","Keep 30 fps across format changes","Full HD sensor rate hold","50 Hz lamp flicker control","Shorter shutter on fast pans",
            "Efficient HEVC bitrate","Live slowdown alert","Frame-rate transition times","Cross-check HDR stream headers","Saved codec and colour audit",
            "Indoor midtone lift","Deep shadow separation","Window highlight shoulder","Neutral lamp highlights","Neutral sample white balance",
            "Green and magenta correction","Yellow saturation limit","Moving edge detail","Motion ghost protection","Indoor split preview")
    )
    fun prefs(c:Context,p:Cam19)=Detail28.prefs(c,p)
    fun default(id:Int)=id in setOf(2,3,4,5,6,7,8,9,11,13,15,16,17,18,19,20,21,22,23,24,25,26,29,31,33,34,35,37,40,41,42,45,46,48,49,56,57,58,59,60,61,62,63,64,68,69,70,73,74,77,78,80,81,82,83,84,85,86,87,88,89,90,91,94,95,96,97,98,99,100,101,102,103,105,106,107,108,109,110,111,112,113,114,115,116,117,118,119,120)
    fun on(c:Context,p:Cam19,id:Int)=prefs(c,p).getBoolean("switch$id",default(id))
    fun value(c:Context,p:Cam19,id:Int,d:Int)=prefs(c,p).getInt("adjust$id",d).coerceIn(0,100)
    fun options(c:Context,p:Cam19):Set<Int>{
        val base=(1..labels.size*20).filter{on(c,p,it)}.toSet()
        if(p.name!="MAIN"||Main13.mode(c)==0)return base
        return (base-setOf(50,51,52,53,54,55,56))+Main13.flags(c)
    }
    fun recipe(c:Context,p:Cam19,q:Detail28):Detail28{
        val f=prefs(c,p)
        val set=options(c,p)
        val lens=if(c is android.app.Activity)c.exposureEngine()?.dioptres42 else null
        val ratio=(c as? DevelopUgandaCameraActivity)?.v273ZoomRatio() ?: 1f
        return Capture53.adjust(c,p,q.copy(indoor46=Indoor46.settings(c,p),gain44=if(75 in set)(value(c,p,75,50)*.24f-12).roundToInt() else 0,
            wind44=if(76 in set)65+value(c,p,76,40) else 0,focus42=lens ?: f.getFloat("lens42",-1f),zoom42=if(c is android.app.Activity)ratio else f.getFloat("zoom42",1f),
            front42=if(36 in set)value(c,p,360,50)*.02f else 1f,far42=if(36 in set)value(c,p,361,50)*.02f else 1f,flags41=set,px41=f.getFloat("pointX",.5f),py41=f.getFloat("pointY",.5f),
            skin41=if(12 in set)value(c,p,12,55)/100f else .5f,
            follow40=q.follow40 || q.adapt31 && (10 in set || 1 in set)))
    }
    fun grade44(c:Context,p:Cam19,mode:ShootMode):Boolean=
        mode==ShootMode.VIDEO || (mode.pro && !mode.still && !mode.motion && on(c,p,if(mode.expert)70 else 69))
    fun panel44(c:Context)="fold44."+android.os.Build.MODEL+"."+if(c.resources.configuration.smallestScreenWidthDp>=600)"inside" else "cover"
    fun fold44(c:Context,p:Cam19)=prefs(c,p).getString(panel44(c),null)
    fun check44(width:Int,height:Int,fps:Double,target:Int,colour:String):String{
        val size=if(target==64)1080 else 2160
        val speed=if(target==62)30 else 60
        val ok=min(width,height)>=size && max(width,height)>=(if(size==2160)3840 else 1920) &&
            abs(fps-speed)<speed*.025 && verify(colour,true).startsWith("Verified")
        return (if(size==2160)"4K" else "1080p")+" HLG"+speed+" · "+(if(ok)"file verified" else "target not met")
    }
    fun distance43(d:Float?)=when{
        d==null || !d.isFinite() || d<0f->"Lens distance unavailable"
        d<.01f->"Focus near infinity"
        else->"Lens setting ≈ %.2f m".format(java.util.Locale.US,1f/d)
    }
    fun native42(id:String?,requested:Float):Float?{
        val lenses=CameraDeviceProbe.latest ?: return null
        val active=lenses.lens(id ?: return null) ?: return null
        fun scale(l:LensReport):Float?{
            val meta=l.characteristics ?: return null
            val mm=meta[android.hardware.camera2.CameraCharacteristics.LENS_INFO_AVAILABLE_FOCAL_LENGTHS]?.firstOrNull() ?:return null
            val width=meta[android.hardware.camera2.CameraCharacteristics.SENSOR_INFO_PHYSICAL_SIZE]?.width ?:return null
            return (mm/width).takeIf{it>0f && it.isFinite()}
        }
        val ref=scale(active) ?:return null
        val ratios=active.children.orEmpty().mapNotNull{key->lenses.lens(key)?.let{scale(it)}?.div(ref)}
        return (ratios+1f).minByOrNull{abs(ln(it/requested))}
    }
    fun sharp42(luma:IntArray,w:Int,h:Int):Int{
        var energy=0.0;var count=0
        for(j in 1 until h-1 step 2)for(i in 1 until w-1 step 2){
            val n=j*w+i
            val edge=abs(luma[n]*4-luma[n-1]-luma[n+1]-luma[n-w]-luma[n+w])
            energy+=min(255,edge);count++
        }
        return (energy/max(1,count)).roundToInt()
    }
    fun lenses():String{
        if(Build.VERSION.SDK_INT<33)return "Lens HDR inventory needs Android 13 or later."
        return CameraDeviceProbe.latest?.lenses?.joinToString("\n"){l->
            "Lens "+l.id+"   ·   "+when {
                l.dynamicRanges==null->"No profile data"
                l.tenBitCandidate(android.hardware.camera2.params.DynamicRangeProfiles.HLG10)->"HLG10 advertised"
                else->"HLG10 not advertised"
            }+if(!l.publicId)"   ·   physical" else ""
        } ?: "Open the camera to read its lens profiles."
    }
    fun verify(info:String,requested:Boolean):String=when{
        info.startsWith("HLG tags only") || info.startsWith("HLG not confirmed")->info
        info.startsWith("HLG HDR") && info.contains("header checked")->"Verified HLG10 · BT.2020 · stream header checked"
        info.contains("HLG HDR") && info.contains("10-bit") && info.contains("BT.2020")->"Verified HLG10 · BT.2020"
        requested && info.contains("SDR")->"Requested HLG10 · saved SDR"
        requested->"HLG10 not confirmed · check the file report"
        else->info.lineSequence().firstOrNull {it.contains("-bit")} ?: "Format unconfirmed"
    }
}

/** Small normalized patch matcher. A weak match reduces correction rather than moving to a bright object. */
internal class LightTrack41(private val plan:Detail28) {
    private var x=plan.px41
    private var y=plan.py41
    private var prior:IntArray?=null
    fun sample(b:Bitmap,scene:Scene31):Scene31 {
        val w=b.width;val h=b.height
        fun luma(x:Int,y:Int):Int{
            val c=b.getPixel(x.coerceIn(0,w-1),y.coerceIn(0,h-1))
            return ((c shr 16 and 255)*54+(c shr 8 and 255)*183+(c and 255)*19) shr 8
        }
        fun patch(u:Float,v:Float):IntArray{
            val a=IntArray(50)
            for(i in 0..48){
                a[i]=luma(((u+(i%7-3)*.021f)*w).roundToInt(),((v+(i/7-3)*.021f)*h).roundToInt())
                a[49]+=a[i]
            }
            a[49]/=49
            for(i in 0..48)a[i]-=a[49]
            return a
        }
        var best=patch(x,y)
        val old=prior
        var score=0f
        if(1 in plan.flags41 && old!=null) {
            score=1000f
            var u=x;var v=y
            for(j in -5..5)for(i in -5..5){
                val cx=x+i*.026f;val cy=y+j*.026f
                if(cx !in .04f.. .96f || cy !in .04f.. .96f)continue
                val a=patch(cx,cy)
                var cost=0f
                for(t in 0..48)cost+=abs(a[t]-old[t])
                cost=cost/49f+.8f*(abs(i)+abs(j))+.05f*abs(a[49]-old[49])
                if(cost<score){score=cost;best=a;u=cx;v=cy}
            }
            if(score<26f){x=u;y=v}
        }
        if(score<26f)prior=best
        return scene.copy(px=x,py=y,subject=best[49]/255f,confidence=(1f-score/34f).coerceIn(0f,1f))
    }
}
