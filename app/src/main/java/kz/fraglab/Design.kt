package kz.fraglab

import android.content.*
import android.graphics.*
import android.graphics.drawable.GradientDrawable
import android.view.*
import android.widget.*
import kotlin.math.*

private var paintings:Bitmap?=null

// The six panels of the artwork share a single decoded bitmap.
open class Panel(ctx:Context,private val corner:Int):FrameLayout(ctx){
    private val outlinePath=Path()
    override fun onSizeChanged(w:Int,h:Int,oldw:Int,oldh:Int){
        super.onSizeChanged(w,h,oldw,oldh)
        val radius=context.dp(corner).toFloat()
        outlinePath.reset()
        outlinePath.addRoundRect(0f,0f,w.toFloat(),h.toFloat(),radius,radius,Path.Direction.CW)
    }
    override fun draw(canvas:Canvas){
        if(canvas.isHardwareAccelerated){super.draw(canvas);return}
        val save=canvas.save()
        canvas.clipPath(outlinePath)
        super.draw(canvas)
        canvas.restoreToCount(save)
    }
}
class Scene(ctx:Context,private val index:Int):Panel(ctx,19){
    private val brush=Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val sheet=paintings?:resources.openRawResource(R.raw.scenes).use{BitmapFactory.decodeStream(it)}.also{paintings=it}
    private val cell=Rect().apply{
        val x=index%2*sheet.width/2
        val y=index/2*sheet.height/3
        set(x+3,y+3,x+sheet.width/2-3,y+sheet.height/3-3)
    }
    init{
        background=shape(ink,ctx.dp(19));clipToOutline=true
        setWillNotDraw(false)
    }
    override fun onDraw(c:Canvas){
        if(width==0||height==0)return
        val w=width.toFloat();val h=height.toFloat()
        // Keep the subject on the right for different screen and font sizes.
        val scale=max(w/cell.width(),h/cell.height())
        val start=w-scale*cell.width()
        val top=(h-scale*cell.height())*.5f
        c.drawBitmap(sheet,cell,RectF(start,top,w,h-top),brush)
        brush.shader=LinearGradient(0f,0f,w,0f,intArrayOf(0xe30a0a15.toInt(),0x9d0b0b15.toInt(),0x00000000),
            floatArrayOf(0f,.37f,.74f),Shader.TileMode.CLAMP)
        c.drawRect(0f,0f,w,h,brush)
        brush.shader=null
    }
}
fun Base.scene(box:LinearLayout,index:Int,min:Int,body:LinearLayout.()->Unit):Scene{
    val banner=Scene(this,index)
    val content=column().apply{minimumHeight=dp(min);gravity=Gravity.CENTER_VERTICAL;pad(16);body()}
    banner.addView(content,F,W)
    with(box){add(banner,10)}
    return banner
}
fun Base.pill(s:String,bgColor:Int,textColor:Int,size:Int=13)=TextView(this).apply{
    text=s;setTextColor(textColor);textSize=size.toFloat();setTypeface(null,Typeface.BOLD)
    background=shape(bgColor,dp(14));gravity=Gravity.CENTER
    setPadding(dp(12),dp(6),dp(12),dp(6))
}
fun Base.section(box:LinearLayout,title:String,end:String="",tap:(()->Unit)?=null){
    with(box.row()){
        minimumHeight=dp(40)
        txt(title,18,fg,true)
        if(end.isNotBlank()){
            val label=TextView(context).apply{
                text=end;textSize=13f;setTextColor(if(tap==null)muted else accent)
                gravity=Gravity.CENTER_VERTICAL
                if(tap!=null)setOnClickListener{tap()}
            }
            addView(label,W,dp(42))
        }
    }
}
fun Base.segments(box:LinearLayout,labels:List<String>,selected:Int,choose:(Int)->Unit){
    with(box.row()){
        background=shape(tile,dp(15));pad(4)
        labels.forEachIndexed{i,label->
            val choice=pill(label,if(i==selected)if(light)bg else color("373B47") else Color.TRANSPARENT,
                if(i==selected)accent else muted,14)
            choice.isSelected=i==selected
            choice.setPadding(dp(3),dp(8),dp(3),dp(8))
            choice.minHeight=dp(40)
            choice.setOnClickListener{if(i!=selected)choose(i)}
            add(choice,3)
        }
    }
}
fun Base.strip(progress:Float,fill:Int,track:Int)=object:View(this){
    private val paint=Paint(Paint.ANTI_ALIAS_FLAG)
    override fun onDraw(c:Canvas){
        val r=height/2f
        paint.color=track;c.drawRoundRect(0f,0f,width.toFloat(),height.toFloat(),r,r,paint)
        paint.color=fill;c.drawRoundRect(0f,0f,width*progress.coerceIn(0f,1f),height.toFloat(),r,r,paint)
    }
}
fun Base.shortcut(label:String,icon:Int,tint:Int,click:()->Unit):View{
    val ctx=this
    return LinearLayout(ctx).apply{
        gravity=Gravity.CENTER;minimumHeight=dp(58);background=shape(tile,dp(16))
        setPadding(dp(8),dp(9),dp(8),dp(9))
        addView(ImageView(context).apply{setImageResource(icon);setColorFilter(tint)},dp(22),dp(22))
        val name=TextView(context).apply{
            text=label;textSize=14f;setTextColor(fg);setTypeface(null,Typeface.BOLD)
            setPadding(dp(8),0,0,0)
        }
        addView(name,W,W)
        setOnClickListener{click()}
    }
}
fun Main.communityTiles(box:LinearLayout){
    with(box.row()){
        for(team in listOf(false,true)){
            val tileBox=Panel(context,16).apply{
                background=shape(if(team)color("251840") else color("123022"),dp(16));clipToOutline=true
                setOnClickListener{people(team)}
            }
            val portrait=cover(demoProfile(team,if(team)0 else 1),false)
            tileBox.addView(portrait,FrameLayout.LayoutParams(dp(76),dp(76),Gravity.END or Gravity.CENTER_VERTICAL))
            val base=if(team)color("251840") else color("123022")
            tileBox.addView(View(context).apply{
                background=GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,intArrayOf(base,base,base and 0x00ffffff))
            },F,F)
            val labels=column().apply{
                setPadding(dp(12),0,0,dp(5));gravity=Gravity.CENTER_VERTICAL
                txt(if(team)t("Команды","Командалар") else t("Тренеры","Бапкерлер"),15,Color.WHITE,true)
                txt(t("Найти  →","Табу  →"),12,if(team)purple else lime,true)
            }
            tileBox.addView(labels,F,F);add(tileBox,9,dp(76))
        }
    }
}
