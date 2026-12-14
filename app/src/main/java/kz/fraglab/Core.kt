package kz.fraglab

import android.content.*
import android.content.res.ColorStateList
import android.database.sqlite.*
import android.graphics.*
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.view.*
import android.widget.*
import androidx.appcompat.app.*
import androidx.core.view.*
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import org.json.JSONObject
import java.time.LocalDate
import kotlin.math.roundToInt

data class Entry(val id:Long,val data:JSONObject){
    operator fun get(field:String)=data.optString(field)
    fun num(field:String)=data.optInt(field)
}
class Store(c:Context,name:String):SQLiteOpenHelper(c,name,null,1){
    override fun onCreate(db:SQLiteDatabase){
        db.execSQL("CREATE TABLE records(id INTEGER PRIMARY KEY AUTOINCREMENT, kind TEXT NOT NULL, payload TEXT NOT NULL)")
        db.execSQL("CREATE INDEX by_kind ON records(kind,id)")
    }
    override fun onUpgrade(db:SQLiteDatabase,old:Int,new:Int){}
    fun all(kind:String):List<Entry> = readableDatabase.rawQuery("SELECT id,payload FROM records WHERE kind=? ORDER BY id DESC",arrayOf(kind)).use { c ->
        buildList { while(c.moveToNext()) add(Entry(c.getLong(0),JSONObject(c.getString(1)))) }
    }
    fun save(kind:String,obj:JSONObject,id:Long=0):Long{
        val values=ContentValues().apply { put("kind",kind);put("payload",obj.toString()) }
        if(id==0L)return writableDatabase.insertOrThrow("records",null,values)
        writableDatabase.update("records",values,"id=?",arrayOf(id.toString()))
        return id
    }
    fun delete(id:Long){writableDatabase.delete("records","id=?",arrayOf(id.toString()))}
}
val maps=listOf("Mirage","Inferno","Dust II","Ancient","Nuke")
fun color(hex:String)=Color.parseColor("#"+hex)
val lime=color("BAFF43")
val ink=color("101217")
val purple=color("AD96FF")
val orange=color("FF814D")
fun Context.dp(n:Int)=(n*resources.displayMetrics.density).roundToInt()
fun View.pad(n:Int){val d=context.dp(n);setPadding(d,d,d,d)}
fun shape(c:Int,r:Int)=GradientDrawable().apply{setColor(c);cornerRadius=r.toFloat()}
const val F=-1
const val W=-2
open class Base:AppCompatActivity(){
    val device by lazy {getSharedPreferences("device",0)}
    val account by lazy {device.getString("active","").orEmpty()}
    val prefs by lazy {getSharedPreferences("player"+account,0)}
    val db by lazy {Store(this,"fraglab"+account+".db")}
    fun authenticate(){
        device.edit().remove("active").apply()
        startActivity(Intent(this,Auth::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK))
        finish()
    }
    fun str(key:String,d:String="")=if(key=="kk")device.getString(key,d)?:d else prefs.getString(key,d)?:d
    fun set(key:String,v:Any){(if(key=="kk")device else prefs).edit().putString(key,v.toString()).apply()}
    fun flag(key:String)=str(key)=="true"
    fun t(ru:String,kk:String)=if(flag("kk"))kk else ru
    val light get()=flag("light")
    val bg get()=if(light)color("F2F4F7") else color("0E1015")
    val fg get()=if(light)ink else Color.WHITE
    val tile get()=if(light)Color.WHITE else color("1B1E26")
    val muted get()=if(light)color("535966") else color("ACB1BF")
    val accent get()=if(light)color("427300") else lime
    val nick get()=str("nick","Aibek")
    override fun onCreate(state:Bundle?){
        delegate.localNightMode=if(light)AppCompatDelegate.MODE_NIGHT_NO else AppCompatDelegate.MODE_NIGHT_YES
        super.onCreate(state)
        WindowCompat.setDecorFitsSystemWindows(window,false)
        WindowCompat.getInsetsController(window,window.decorView).apply{
            isAppearanceLightStatusBars=light;isAppearanceLightNavigationBars=light
        }
    }
    fun insets(v:View){
        v.setBackgroundColor(bg)
        ViewCompat.setOnApplyWindowInsetsListener(v){view,ins->
            val b=ins.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout() or WindowInsetsCompat.Type.ime())
            view.setPadding(b.left,b.top,b.right,b.bottom)
            WindowInsetsCompat.CONSUMED
        }
    }
    override fun onDestroy(){db.close();super.onDestroy()}
    fun toast(msg:String)=Toast.makeText(this,msg,Toast.LENGTH_SHORT).show()
    fun open(url:String){runCatching{startActivity(Intent(Intent.ACTION_VIEW,Uri.parse(url)))}.onFailure{toast(t("Нет браузера","Браузер жоқ"))}}
    fun share(txt:String){startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply{type="text/plain";putExtra(Intent.EXTRA_TEXT,txt)},null))}
    fun edit(kind:String,id:Long=0){startActivity(Intent(this,Editor::class.java).putExtra("kind",kind).putExtra("id",id))}
    fun column()=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL}
    fun scroll(box:LinearLayout):ScrollView=ScrollView(this).apply{addView(box,F,W);isFillViewport=true;box.setPadding(dp(15),0,dp(15),dp(24))}
    fun LinearLayout.add(v:View,space:Int=7,height:Int=W,weight:Float=1f){
        val horizontal=orientation==LinearLayout.HORIZONTAL
        addView(v,LinearLayout.LayoutParams(if(horizontal)0 else F,height,if(horizontal)weight else 0f).apply{
            if(horizontal && childCount>0)marginStart=dp(space) else if(!horizontal)topMargin=dp(space)
        })
    }
    fun LinearLayout.row()=LinearLayout(context).also{it.gravity=Gravity.CENTER_VERTICAL;add(it)}
    fun LinearLayout.txt(s:String,size:Int=15,c:Int=fg,bold:Boolean=false,weight:Float=1f)=TextView(context).also{
        it.text=s;it.textSize=size.toFloat();it.setTextColor(c);if(bold)it.setTypeface(Typeface.DEFAULT,Typeface.BOLD)
        add(it,5,weight=weight)
    }
    fun LinearLayout.title(s:String)=txt(s,23,fg,true)
    fun LinearLayout.action(s:String,hot:Boolean=false,click:()->Unit)=MaterialButton(context).also{
        it.text=s;it.isAllCaps=false;it.letterSpacing=0f;it.textSize=14f;it.cornerRadius=dp(14)
        it.backgroundTintList=ColorStateList.valueOf(if(hot)lime else if(light)color("E3E7EE") else color("2C303A"))
        it.setTextColor(if(hot)ink else fg);it.setPadding(dp(8),dp(9),dp(8),dp(9));it.minimumWidth=0
        it.setOnClickListener{click()};add(it,4)
    }
    fun LinearLayout.card(c:Int=tile,click:(()->Unit)?=null,body:LinearLayout.()->Unit):MaterialCardView{
        val v=MaterialCardView(context)
        v.radius=dp(18).toFloat();v.cardElevation=0f;v.strokeWidth=0;v.setCardBackgroundColor(c)
        val box=column();box.pad(14);box.body();v.addView(box,F,W)
        if(click!=null)v.setOnClickListener{click()}
        add(v,11);return v
    }
    fun LinearLayout.field(label:String,value:String="",num:Boolean=false)=EditText(context).also{
        txt(label,13,muted);it.setText(value);it.setTextColor(fg);it.isSingleLine=true
        if(num)it.inputType=android.text.InputType.TYPE_CLASS_NUMBER
        it.filters=arrayOf(android.text.InputFilter.LengthFilter(220));add(it,1)
    }
    fun choose(label:String,items:List<String>,cb:(Int)->Unit){
        AlertDialog.Builder(this).setTitle(label).setItems(items.toTypedArray()){_,j->cb(j)}.show()
    }
    fun confirm(cb:()->Unit){AlertDialog.Builder(this).setMessage(t("Удалить запись?","Жазба жойылсын ба?")).setNegativeButton(t("Отмена","Бас тарту"),null).setPositiveButton(t("Удалить","Жою")){_,_->cb()}.show()}
    fun history()=db.all("session")
    fun streak():Int{
        val days=history().map{it["date"]}.toSet()
        var day=LocalDate.now()
        if(day.toString() !in days)day=day.minusDays(1)
        var n=0
        while(day.toString() in days){n++;day=day.minusDays(1)}
        return n
    }
}
