package kz.fraglab

import android.graphics.*
import android.view.*
import android.widget.*
import org.json.JSONObject
import kotlin.math.*

val playerKeys=listOf("photo","banner")
fun Base.playerArt()=JSONObject(str("playerArt","{}"))
fun Base.playerAvatar(photo:String,size:Int,icon:String):View{
    val avatar=if(photo.isEmpty())TextView(this).apply{
        text=icon;textSize=size*.45f;gravity=Gravity.CENTER;setTextColor(Color.WHITE)
    } else artImage(photo,small=size<60,localOnly=true)
    avatar.background=shape(color("392F57"),dp(size))
    avatar.clipToOutline=true
    avatar.contentDescription=t("Фото игрока","Ойыншы фотосы")
    return avatar
}

// Vector landscape for profiles without a custom banner.
private class Skyline(ctx:Base):View(ctx){
    private val brush=Paint(Paint.ANTI_ALIAS_FLAG)
    override fun onDraw(c:Canvas){
        val w=width.toFloat();val h=height.toFloat()
        brush.shader=LinearGradient(0f,0f,w,h,color("322664"),color("B18AFC"),Shader.TileMode.CLAMP)
        c.drawRect(0f,0f,w,h,brush)
        brush.shader=null
        brush.color=color("D9FF87")
        c.drawCircle(.74f*w,.45f*h,.265f*h,brush)
        brush.color=0x80ffffff.toInt()
        repeat(43){i->c.drawCircle((i*113%151)/151f*w,(i*31%61)/110f*h,if(i%5==0)2.8f else 1.4f,brush)}
        for(layer in 0..2){
            val ridge=Path()
            ridge.moveTo(0f,h)
            for(j in 0..150){
                val x=j/150f
                val y=.49f+layer*.19f+.115f*sin(x*13+layer*4)+.056f*sin(x*28-layer)+.022f*sin(j*1.33f)
                ridge.lineTo(x*w,y*h)
            }
            ridge.lineTo(w,h);ridge.close()
            brush.color=listOf(color("6445AB"),color("39266E"),color("191731"))[layer]
            c.drawPath(ridge,brush)
        }
    }
}
fun Base.playerHeader(b:LinearLayout,art:JSONObject,icon:String,edit:(()->Unit)?=null){
    val frame=FrameLayout(this)
    val banner=art.optString("banner")
    val cover=if(banner.isEmpty())Skyline(this) else artImage(banner,localOnly=true)
    cover.background=shape(tile,dp(19));cover.clipToOutline=true
    cover.contentDescription=t("Баннер игрока","Ойыншы баннері")
    val height=dp(((resources.configuration.screenWidthDp-30)*.4f).toInt().coerceIn(106,208))
    frame.addView(cover,F,height)
    val ring=FrameLayout(this).apply{background=shape(bg,dp(50));pad(4)}
    ring.addView(playerAvatar(art.optString("photo"),84,icon),F,F)
    frame.addView(ring,FrameLayout.LayoutParams(dp(92),dp(92)).apply{leftMargin=dp(14);topMargin=height-dp(48)})
    if(edit!=null){
        ring.setOnClickListener{edit()};cover.setOnClickListener{edit()}
        val button=TextView(this).apply{
            text="✎   "+t("Изменить профиль","Өзгерту")
            setTextColor(ink);textSize=13f;setTypeface(null,Typeface.BOLD)
            gravity=17;background=shape(lime,dp(18))
            setPadding(dp(13),0,dp(13),0);setOnClickListener{edit()}
        }
        frame.addView(button,FrameLayout.LayoutParams(W,dp(38),Gravity.END).apply{topMargin=height+dp(7);marginEnd=dp(3)})
    }
    with(b){add(frame,8)}
}
