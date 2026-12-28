package com.sentongoharuna.pulse

/** Portable designs contain visual choices only. Local photo IDs never cross the file boundary. */
internal data class Theme112(
    val from:Int=0x123447,val to:Int=0x081421,val edge:Int=0x64edce,val ink:Int=0xf2f7ff,
    val angle:Int=45,val opacity:Int=97,val radius:Int=20,val width:Int=10,
    val pattern:Int=1,val detail:Int=32,val scale:Int=100,val inset:Int=1,
    val lamp:Int=0,val photoMix:Int=30,val photo:String=""
){
    fun encode(local:Boolean=true):String{
        val fields=listOf(from,to,edge,ink,angle,opacity,radius,width,pattern,detail,scale,inset,lamp,photoMix)
        return "DU1055,"+fields.joinToString(",")+if(local && photo.isNotEmpty())",$photo" else ""
    }
    fun palette(i:Int,rgb:Int)=when(i){
        0->copy(from=rgb)
        1->copy(to=rgb)
        2->copy(edge=rgb)
        else->copy(ink=rgb)
    }
    companion object{
        val names=listOf("Glacier","Graphite","Amethyst","Solar","Tide","Rose","Carbon","Jade")
        val samples=listOf(Theme112(),
            Theme112(0x24272a,0x07080a,0xd8e3eb,pattern=0,radius=8,width=6),
            Theme112(0x241947,0x0a162b,0xcdb0ff,angle=135,pattern=3,detail=55),
            Theme112(0x493123,0x151118,0xffc472,pattern=4,radius=12),
            Theme112(0x103052,0x021631,0x86daff,opacity=77,pattern=3,angle=90),
            Theme112(0x451e34,0x180e22,0xffacc2,radius=29,pattern=1),
            Theme112(0x050506,0x111214,0xffffff,pattern=0,width=0,radius=30),
            Theme112(0x103730,0x06181c,0x7bffc7,pattern=2,detail=54))
        private val bounds=listOf(0..0xffffff,0..0xffffff,0..0xffffff,0..0xffffff,0..360,0..100,
            0..42,0..35,0..4,0..100,80..120,0..8,0..2,0..95)
        fun read(s:String?,local:Boolean=true):Theme112?{
            if(s==null || s.length>230)return null
            val a=s.trim().split(",")
            if(a.first()!="DU1055" || (a.size!=15 && !(local && a.size==16)))return null
            val n=bounds.mapIndexed{i,b->a[i+1].toIntOrNull()?.takeIf{it in b}?:return null}
            val pic=a.getOrNull(15).orEmpty()
            if(pic.isNotEmpty() && !pic.matches(Regex("[0-9a-f]{32}")))return null
            return Theme112(n[0],n[1],n[2],n[3],n[4],n[5],n[6],n[7],n[8],n[9],n[10],n[11],n[12],n[13],pic)
        }
    }
}
