package com.sentongoharuna.pulse

/** Strict allowlist for interchange. Never include account, credentials or permission preferences. */
internal object GlassProfile93 {
    val names=listOf("Liquid Black","Crystal Silver","Ocean Blue","Graphite Pro","Pure White","Adaptive")
    data class Option(val title:String,val labels:List<String>,val initial:Int=0)
    val options=linkedMapOf(
        "base" to Option("Base interface",listOf("Liquid Glass","Camera 92 Classic")),
        "palette" to Option("Colour",names),
        "power" to Option("Rendering",listOf("Balanced","Ultra","Efficiency")),
        "opacity" to Option("Glass",listOf("Frosted","Clear","Opaque")),
        "light" to Option("Edge reflections",listOf("Soft","Bright","Off")),
        "edge" to Option("Outline",listOf("Fine","Bright","High contrast")),
        "round" to Option("Corners",listOf("Rounded","Capsule","Square")),
        "pace" to Option("Motion",listOf("Natural","Quick","Reduced")),
        "touch" to Option("Feedback",listOf("Light","Firm","Off")),
        "type" to Option("Island text",listOf("Normal","Large","Extra large")),
        "spacing" to Option("Control spacing",listOf("Regular","Relaxed","Compact")),
        "icons" to Option("Island icons",listOf("Normal","Large","Small")),
        "reach" to Option("Reach",listOf("Centre","Left","Right")),
        "anchor" to Option("Expanded Island position",listOf("Bottom","Top","Centre")),
        "size" to Option("Island width",listOf("Standard","Narrow","Wide")),
        "rank" to Option("Activity priority",Order09.ranks.map{row->row.joinToString(" › "){listOf("Alerts","Calls","Camera","Transfers")[it]}}),
        "level" to Option("Opening view",listOf("Micro","Compact","Standard","Expanded","Console"),2),
        "double" to Option("Double tap",listOf("Call check","Messages","Transfers","Appearance")),
        "blur" to Option("Backdrop blur",listOf("Automatic","Off")),
        "caption" to Option("Caption colour",listOf("Original","Ice","Mint","Yellow")),
        "captionBack" to Option("Caption panel",listOf("Original","Graphite","Black")),
        "contrast" to Option("High contrast",listOf("Off","On"))
    )
    fun clean(values:Map<String,*>)=options.mapValues{(key,entry)->
        (values[key] as? Int)?.takeIf{it in entry.labels.indices}?:entry.initial
    }
    fun decode(values:Map<String,*>):Map<String,Int>{
        val migrated=if(values.keys==options.keys-"rank")values+("rank" to 0)else values
        require(migrated.keys==options.keys)
        return clean(migrated).also{require(it==migrated)}
    }
    fun budget(power:Int,saver:Boolean,hot:Boolean,recording:Boolean)=
        if(saver || hot || recording)2 else power
    fun clampLevel(level:Int)=level.coerceIn(0,4)
}
