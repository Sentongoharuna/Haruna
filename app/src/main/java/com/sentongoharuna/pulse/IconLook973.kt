package com.sentongoharuna.pulse

/** Versioned, bounded profile. Each slot is independent of viewfinder and glass settings. */
internal class IconLook973 {
    companion object {
        val names=listOf("Main","Live","TikTok","Status","Interview","Workflow","Cinematic")
        val styles=listOf("Solid","Outline","Two-tone","Glass","Classic DU")
        val blends=listOf("Flat","Horizontal","Vertical","Diagonal","Radial")
        val presets=listOf("DU Dynamic Glass","Liquid Crystal","Professional Black","Golden Cinema","Neon Night",
            "Minimal White","Ocean Blue","African Sunset","Transparent","Classic DU")
        const val STYLE=0; const val FIRST=1; const val SECOND=2; const val SYNC=3
        const val MIX=4; const val ALPHA=5; const val SIZE=6; const val GLOW=7
        const val LIGHT=8; const val WIDTH=9; const val SOFT=10; const val POWER=11
        const val SPEED=12; const val PULSE=13; const val MOTION=14; const val TOUCH=15
        private val ranges=listOf(0..4,0..0xffffff,0..0xffffff,0..1,0..4,1..100,65..125,0..0xffffff,
            0..100,0..100,0..100,0..100,25..200,25..200,0..100,0..2)
        fun decode(raw:String):IconLook973 {
            require(raw.length<=1500)
            val rows=raw.trim().split("|")
            require(rows.size in 7..8 && rows.first()=="DU973.1")
            return IconLook973().apply {
                for(i in 0 until rows.size-1){
                    val values=rows[i+1].split(",")
                    require(values.size==ranges.size)
                    for(j in values.indices)slots[i][j]=values[j].toInt().also{require(it in ranges[j])}
                }
            }
        }
        fun preset(n:Int):IconLook973 {
            require(n in presets.indices)
            if(n==0)return IconLook973()
            val a=listOf(0,0xc4faff,0x131821,0xffdf82,0xf882ef,0xffffff,0x9cecff,0xffc781,0xe5f8ff,0xffffff)[n]
            val b=listOf(0,0x73acf9,0x586373,0xfb982a,0x53f6ff,0xffffff,0x2274ff,0xfb526b,0xa8efeb,0xffffff)[n]
            return IconLook973().apply {for(row in slots){
                row[SYNC]=0;row[FIRST]=a;row[SECOND]=b;row[GLOW]=b
                row[STYLE]=listOf(0,3,0,0,2,0,0,0,1,4)[n]
                row[MIX]=listOf(0,3,0,2,1,0,4,3,0,0)[n]
                row[POWER]=when(n){4->80;2,5,9->0;else->25}
                if(n==8)row[ALPHA]=65
                if(n==9 || n==5)row[MOTION]=0
            }}
        }
    }
    val slots=Array(names.size){i->intArrayOf(if(i==2)2 else 0,0xa5efff,if(i==2)0xff627e else 0x78f6bd,1,
        0,100,100,0x64dcff,90,40,70,20,100,100,55,1)}
    fun encode()=slots.joinToString("|","DU973.1|"){it.joinToString(",")}
}
