package com.sentongoharuna.pulse

/** Portable designs contain visual choices only. Local photo IDs never cross the file boundary. */
internal data class Theme112(
    val from:Int=0x123447,val to:Int=0x081421,val edge:Int=0x00cbaf,val ink:Int=0xf2f7ff,
    val angle:Int=45,val opacity:Int=97,val radius:Int=20,val width:Int=10,
    val pattern:Int=1,val detail:Int=32,val scale:Int=100,val inset:Int=1,
    val lamp:Int=0,val photoMix:Int=30,val photo:String="",
    val line:Int=0,val interval:Int=6,val relief:Int=0,val depth:Int=60,val light:Int=315
){
    fun encode(local:Boolean=true):String{
        val fields=listOf(from,to,edge,ink,angle,opacity,radius,width,pattern,detail,scale,inset,lamp,photoMix)
        val style=if(line==0 && interval==6 && relief==0 && depth==60 && light==315)""
            else ",$line,$interval,$relief,$depth,$light"
        return "DU1055,"+fields.joinToString(",")+style+if(local && photo.isNotEmpty())",$photo" else ""
    }
    fun palette(i:Int,rgb:Int)=when(i){
        0->copy(from=rgb)
        1->copy(to=rgb)
        2->copy(edge=rgb)
        else->copy(ink=rgb)
    }
    companion object{
        val lines=listOf("Solid","Dashes","Dots","Double","Dash and dot")
        val surfaces=listOf("Flat","Raised","Recessed","Polished metal")
        val names=listOf("Glacier","Graphite","Amethyst","Solar","Tide","Rose","Carbon","Jade","Spectrum","Studio amber","Paper","Signal red")
        val samples=listOf(Theme112(),
            Theme112(0x24272a,0x07080a,0xd8e3eb,pattern=0,radius=8,width=6),
            Theme112(0x241947,0x0a162b,0xb173ff,angle=135,pattern=3,detail=55),
            Theme112(0x493123,0x151118,0xffb700,pattern=4,radius=12),
            Theme112(0x103052,0x021631,0x00baff,opacity=77,pattern=3,angle=90),
            Theme112(0x451e34,0x180e22,0xff3985,radius=29,pattern=1),
            Theme112(0x050506,0x111214,0xffffff,pattern=0,width=0,radius=30),
            Theme112(0x103730,0x06181c,0x00cf78,pattern=2,detail=54),
            Theme112(0x08090b,0x020204,0x4be6cb,pattern=5,detail=76,width=5,radius=21),
            Theme112(0x1c1c20,0x090a0b,0xffb700,pattern=6,detail=66,width=8,radius=14),
            Theme112(0xeeeeec,0xfefefe,0x993014,ink=0x15171b,pattern=7,detail=32,width=9,radius=22),
            Theme112(0x151922,0x090a0e,0xff6140,pattern=7,detail=67,width=7,radius=18))
        private val bounds=listOf(0..0xffffff,0..0xffffff,0..0xffffff,0..0xffffff,0..360,0..100,
            0..42,0..35,0..9,0..100,80..120,0..8,0..2,0..95)
        fun read(s:String?,local:Boolean=true):Theme112?{
            if(s==null || s.length>230)return null
            val a=s.trim().split(",")
            val extra=a.size>=20
            val count=if(extra)20 else 15
            if(a.first()!="DU1055" || (a.size!=count && !(local && a.size==count+1)))return null
            val n=bounds.mapIndexed{i,b->a[i+1].toIntOrNull()?.takeIf{it in b}?:return null}
            val pic=a.getOrNull(count).orEmpty()
            if(pic.isNotEmpty() && !pic.matches(Regex("[0-9a-f]{32}")))return null
            val base=Theme112(n[0],n[1],n[2],n[3],n[4],n[5],n[6],n[7],n[8],n[9],n[10],n[11],n[12],n[13],pic)
            if(!extra)return base
            val m=listOf(lines.indices,2..16,surfaces.indices,0..100,0..360).mapIndexed{i,range->
                a[i+15].toIntOrNull()?.takeIf{it in range}?:return null
            }
            return base.copy(line=m[0],interval=m[1],relief=m[2],depth=m[3],light=m[4])
        }
    }
}
