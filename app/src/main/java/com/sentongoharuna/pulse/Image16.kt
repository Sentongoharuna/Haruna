package com.sentongoharuna.pulse

import kotlin.math.*

internal object Image16 {
    // Use pixel centres in the full oriented frame, including on overlapping stripes.
    private inline fun <T> sample(w:Int,h:Int,x:Int,y:Int,dw:Int,dh:Int,blend:(Int,Int,Int,Int,Float,Float)->T):T{
        val u=((x+.5f)*w/dw-.5f).coerceIn(0f,w-1f)
        val v=((y+.5f)*h/dh-.5f).coerceIn(0f,h-1f)
        val a=u.toInt();val b=v.toInt()
        val i=b*w+a;val j=b*w+min(a+1,w-1)
        val step=if(b+1<h)w else 0
        return blend(i,j,i+step,j+step,u-a,v-b)
    }
    fun matte(mask:FloatArray,w:Int,h:Int,dw:Int,dh:Int,top:Int=0,rows:Int=dh):FloatArray{
        require(mask.size==w*h&&top>=0&&rows>0&&top+rows<=dh)
        return FloatArray(dw*rows){n->
            sample(w,h,n%dw,top+n/dw,dw,dh){a,b,c,d,x,y->
                ((mask[a]*(1-x)+mask[b]*x)*(1-y)+(mask[c]*(1-x)+mask[d]*x)*y).coerceIn(0f,1f)
            }
        }
    }

    /** Downsample only background contributions. Foreground colours should not bleed
     * into the blur beside a face. Four cells blend at each destination pixel. */
    class Soft(val pixels:IntArray,val width:Int,val height:Int){
        fun render(w:Int,h:Int,top:Int,rows:Int,active:()->Boolean):IntArray{
            val out=IntArray(w*rows)
            for(y in 0 until rows){
                if(y%16==0)check(active())
                for(x in 0 until w){
                    sample(width,height,x,y+top,w,h){a,b,c,d,u,v->
                        var argb=0
                        for(shift in 0..24 step 8){
                            val p=(pixels[a] ushr shift and 255)*(1-u)+(pixels[b] ushr shift and 255)*u
                            val q=(pixels[c] ushr shift and 255)*(1-u)+(pixels[d] ushr shift and 255)*u
                            argb=argb or (((1-v)*p+v*q).roundToInt() shl shift)
                        }
                        out[y*w+x]=argb

                    }
                }
            }
            return out
        }
    }
    fun soften(p:IntArray,w:Int,mask:FloatArray,active:()->Boolean):Soft{
        val h=p.size/w
        val dw=max(1,w/22);val dh=max(1,h/22)
        val cells=IntArray(dw*dh)
        for(y in 0 until dh){
            check(active())
            for(x in 0 until dw){
                var weight=0f;var red=0f;var green=0f;var blue=0f
                for(j in y*h/dh until (y+1)*h/dh)for(i in x*w/dw until (x+1)*w/dw){
                    val z=j*w+i;val col=p[z]
                    val f=1f-mask[z];val a=f*f
                    red+=(col shr 16 and 255)*a;green+=(col shr 8 and 255)*a;blue+=(col and 255)*a
                    weight+=a
                }
                if(weight>1)cells[y*dw+x]=Still14.rgb(red/weight,green/weight,blue/weight)
            }
        }
        // Borrow a neighbouring background for empty boundary cells.
        val side=cells.copyOf()
        for(i in cells.indices)if(cells[i]==0){
            val x=i%dw;val y=i/dw
            for(d in intArrayOf(-dw,dw,if(x>0)-1 else 0,if(x+1<dw)1 else 0)){
                val c=side.getOrNull(i+d)?:continue
                if(c!=0){cells[i]=c;break}
            }
            if(cells[i]==0)cells[i]=p[y*h/dh*w+x*w/dw]
        }
        return Soft(cells,dw,dh)
    }

    fun chromaMismatch(a:Int,b:Int):Boolean{
        val r=(a shr 16 and 255)-(b shr 16 and 255)
        val g=(a shr 8 and 255)-(b shr 8 and 255)
        val blue=(a and 255)-(b and 255)
        return max(r,max(g,blue))-min(r,min(g,blue))>58
    }
    /** Refuse to amplify a flat patch's noise or cross a local extreme. */
    fun sharpen(l:Int,left:Int,right:Int,up:Int,down:Int,strong:Boolean):Float{
        val hi=max(max(left,right),max(up,down));val lo=min(min(left,right),min(up,down))
        val weight=((hi-lo-4)/16f).coerceIn(0f,1f)
        val amount=(4*l-left-right-up-down)*(if(strong).13f else .065f)*weight
        return amount.coerceIn(-min(10,max(0,l-lo)).toFloat(),min(10,max(0,hi-l)).toFloat())
    }
}
