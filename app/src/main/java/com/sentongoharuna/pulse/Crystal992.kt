package com.sentongoharuna.pulse

/** Portable, versioned, appearance-only document. Keys and ranges are fixed across locales. */
internal data class Crystal992(val values:Map<String,Int> = emptyMap()){
    operator fun get(k:String)=values[k]?:defaults.getValue(k)
    fun on(k:String)=get(k)>0
    fun edit(k:String,n:Int):Crystal992{
        require(k in defaults && n in range(k))
        return copy(values=values+(k to n))
    }
    fun opacity(k:String)=((100-get(k))*255+50)/100
    fun encode()="DU992\n"+defaults.keys.joinToString("\n"){it+"="+get(it)}
    fun stops()=listOf("surface","second","third","fourth").take(get("stops"))
    fun label()=names[get("preset")]
    companion object{
        val names=listOf("Crystal Clear","Midnight","Cinema Gold","Aurora","Emerald","Sunset","Titanium","Ivory","Ruby","Original")
        val pigments=linkedMapOf("surface" to "Buttons","card" to "Cards","edge" to "Rings","ink" to "Text",
            "icon" to "Icons","base" to "Panels","track" to "Sliders","island" to "Island","second" to "Stop 2","third" to "Stop 3","fourth" to "Stop 4")
        val defaults=linkedMapOf("preset" to 0,"buttons" to 85,"cards" to 80,"panels" to 95,"menus" to 76,"notices" to 40,
            "shade" to 10,"blur" to 8,"light" to 35,"intensity" to 100,"surface" to 0x0a1929,"card" to 0x142e46,
            "edge" to 0xc7e4f4,"ink" to 0xffffff,"icon" to 0x69cfff,"base" to 0x081321,"track" to 0x69ddff,"island" to 0x122233,
            "second" to 0x25579b,"third" to 0x20d2df,"fourth" to 0xd966fb,"angle" to 0,"stops" to 2,"blend" to 0,
            "speed" to 50,"bounce" to 30,"move" to 50,"breath" to 50,"shape" to 0,"radius" to 14,
            "size" to 100,"weight" to 0,"spacing" to 0,"digits" to 1,"still" to 0,"halo" to 1,"sun" to 0,"bold" to 0,
            "steady" to 0,"avoid" to 1,"short" to 1,"quiet" to 0,"override" to 0,"labels" to 0,"progress" to 1)
        fun range(k:String)=when(k){
            in pigments->0..0xffffff
            "preset"->0..9
            "stops"->2..4
            "shape"->0..4
            "angle"->0..7
            "radius"->0..48
            "weight"->0..2
            "size"->85..135
            "shade"->0..85
            "digits","still","halo","sun","bold","steady","avoid","short","quiet","override","labels","progress"->0..1
            else->0..100
        }
        fun decode(raw:String):Crystal992?=runCatching{
            require(raw.length<=4096)
            val rows=raw.trim().lines()
            require(rows.first()=="DU992" && rows.size==defaults.size+1)
            val fields=rows.drop(1).associate{line->
                val k=line.substringBefore('=')
                val v=line.substringAfter('=').toInt()
                require(k in defaults && v in range(k))
                k to v
            }
            require(fields.keys==defaults.keys)
            Crystal992(fields)
        }.getOrNull()
        fun preset(i:Int):Crystal992{
            val c=listOf(0xc7e4f4,0x429cff,0xffcb78,0x9ffaff,0x6aefbe,0xffac72,0xc4ced9,0x354858,0xff607a,0x98e6ff)[i]
            val b=listOf(0x0a1929,0x01040c,0x1a1006,0x5929ac,0x053129,0xaf265e,0x27333e,0xfff6da,0x570e26,0x101820)[i]
            var v=Crystal992().edit("preset",i)
            if(i==0||i==9)return v
            for(k in listOf("surface","card","base","island"))v=v.edit(k,b)
            for(k in listOf("edge","icon","track"))v=v.edit(k,c)
            v=v.edit("override",1).edit("buttons",57).edit("cards",46).edit("light",67)
            if(i==7)v=v.edit("ink",0x102739).edit("menus",16).edit("notices",12).edit("cards",18).edit("buttons",20)
            if(i==3||i==5)v=v.edit("blend",86).edit("stops",3).edit("angle",1).edit("breath",80)
            if(i==5)v=v.edit("second",0xef6236).edit("third",0xffbf49)
            return v
        }
        // 4 bits/channel. Average actual pixels in each bin instead of returning bucket midpoints.
        fun palette(pixels:IntArray):List<Int>{
            val bins=mutableMapOf<Int,IntArray>()
            for(c in pixels){
                if((c ushr 24)<128)continue
                val r=(c shr 16) and 255;val g=(c shr 8) and 255;val b=c and 255
                val bin=bins.getOrPut((r/16)*256+g/16*16+b/16){IntArray(4)}
                bin[0]++;bin[1]+=r;bin[2]+=g;bin[3]+=b
            }
            return bins.values.sortedByDescending{it[0]}.take(6).map{(n,r,g,b)->(r/n shl 16) or (g/n shl 8) or (b/n)}
        }
    }
}
