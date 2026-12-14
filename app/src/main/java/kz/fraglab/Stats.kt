package kz.fraglab
import android.graphics.*
import android.view.*
import android.widget.*
import androidx.recyclerview.widget.*
import androidx.appcompat.app.AlertDialog
import org.json.*
import java.time.LocalDate
import java.net.*
import kotlin.math.*

data class Account(val name:String,val level:String,val elo:String,val rows:List<Entry>)
fun Base.face():Account{
    val o=runCatching{JSONObject(str("cache"))}.getOrNull()
    if(o!=null){
        val list=o.getJSONArray("rows")
        return Account(o.getString("name"),o.optString("level"),o.optString("elo"),List(list.length()){Entry(0,list.getJSONObject(it))})
    }
    return Account(t("ДЕМО","ҮЛГІ")+" · Aibek","8","1642",List(50){j->
        val win=(j*7%10)<6
        Entry(0,JSONObject().put("map",maps[(j*3+j/3)%5]).put("date",LocalDate.now().minusDays(j/2L))
            .put("k",15+j%11).put("d",12+j%9).put("a",3+j%4).put("hs",8+j%6)
            .put("us",if(win)13 else 6+j%6).put("them",if(win)5+j%7 else 13))
    })
}
fun Entry.result()=num("us").compareTo(num("them"))
fun Base.metricsIn(b:LinearLayout,rows:List<Entry>){
    val k=rows.sumOf{it.num("k")};val d=rows.sumOf{it.num("d")}
    fun pct(x:Int,y:Int)=if(y==0)"—" else (100.0*x/y).roundToInt().toString()+"%"
    with(b){
        row().apply{
            listOf("K/D" to if(d==0)"—" else "%.2f".format(k.toDouble()/d),t("Победы","Жеңістер") to pct(rows.count{it.result()>0},rows.size),"HS" to pct(rows.sumOf{it.num("hs")},k)).forEach{(title,v)->
                val col=column();add(col);col.txt(v,20,fg,true).gravity=17;col.txt(title,12,muted).gravity=17
            }
        }
    }
}
fun Page.request(path:String,body:JSONObject?=null,done:(JSONObject)->Unit){
    val host=a
    val server=host.str("server")
    if(server.isBlank()){host.edit("network");return}
    host.toast(host.t("Загрузка…","Жүктелуде…"))
    Thread{
        val res=runCatching{
            val c=URL(server+path).openConnection() as HttpURLConnection
            try{
                c.connectTimeout=8000;c.readTimeout=15000;c.instanceFollowRedirects=false
                if(body!=null){c.doOutput=true;c.setRequestProperty("Content-Type","application/json");c.outputStream.use{it.write(body.toString().toByteArray())}}
                JSONObject(c.inputStream.bufferedReader().use{it.readText()})
            }finally{c.disconnect()}
        }
        host.runOnUiThread{
            if(isAdded && view!=null && host.str("server")==server){
                runCatching{done(res.getOrThrow());refresh()}.onFailure{host.toast(host.t("Проверьте сервер, ник и доступ к API","Серверді, атты және API рұқсатын тексеріңіз"))}
            }
        }
    }.start()
}
class Stats:Page(){
    override fun Main.draw(b:LinearLayout){with(b){
        title(labels[3])
        val online=str("statsMode","face")=="face"
        segments(this,listOf("FACEIT",t("Мои матчи","Матчтарым")),if(online)0 else 1){
            set("statsMode",if(it==0)"face" else "local");refresh()
        }
        val account=face()
        val quantity=str("quantity","20").toInt()
        var data=if(online)account.rows.take(quantity) else db.all("match").sortedByDescending{it["date"]}
        if(online){
            card{
                txt(account.name,17,accent,true)
                txt("LVL "+account.level+"     /     "+account.elo+" ELO",21,fg,true)
                row().apply{
                    action(t("Обновить","Жаңарту")){request("/face?nick="+URLEncoder.encode(str("faceNick",nick),"UTF-8")){it.getJSONArray("rows");it.getString("name");set("cache",it)}}
                    action(t("Настроить","Баптау")){edit("network")}
                }
            }
            segments(this,listOf(20,50).map{it.toString()+t(" матчей"," матч")},if(quantity==20)0 else 1){
                set("quantity",if(it==0)20 else 50);refresh()
            }
        }else{
            action(t("+ Добавить матч","+ Матч қосу"),true){edit("match")}
            val days=str("days","0").toLong()
            val periods=listOf(0,7,30)
            segments(this,listOf(t("Все","Барлығы"),t("7 дней","7 күн"),t("30 дней","30 күн")),periods.indexOf(days.toInt())){
                set("days",periods[it]);refresh()
            }
            if(days>0)data=data.filter{it["date"]>=LocalDate.now().minusDays(days-1).toString()}
        }
        val options=listOf(t("Все карты","Барлық карталар"))+data.map{it["map"]}.distinct()
        val selected=str("filter$online")
        action("⌕   "+(options.drop(1).find{it==selected}?:options.first())){choose(labels[1],options){set("filter$online",if(it==0)"" else options[it]);refresh()}}
        if(selected in options.drop(1))data=data.filter{it["map"]==selected}
        if(data.isEmpty()){txt(t("Пока нет матчей за этот период","Осы кезеңде матчтар жоқ"));return}
        card{
            metricsIn(this,data)
            txt(t("Матчи","Матчтар")+"  "+data.size+"   ·   W "+data.count{it.result()>0}+"   D "+data.count{it.result()==0}+"   L "+data.count{it.result()<0},14,muted)
            txt(t("Динамика K/D","K/D өзгерісі")+"  ·  "+t("старые → новые","ескі → жаңа"),12,muted)
            val points=data.reversed().map{it.num("k").toFloat()/max(1,it.num("d"))}
            add(object:View(context){
                override fun onDraw(c:Canvas){
                    val p=Paint(Paint.ANTI_ALIAS_FLAG)
                    val top=max(1f,points.max())*1.1f
                    fun x(j:Int)=if(points.size==1)width*.5f else 8+(width-16f)*j/(points.size-1)
                    fun y(j:Int)=height-8-(height-16)*points[j]/top
                    p.color=muted;p.alpha=52;p.strokeWidth=dp(1).toFloat()
                    val baseline=height-8-(height-16)/top
                    c.drawLine(0f,baseline,width.toFloat(),baseline,p)
                    val line=Path().apply{moveTo(x(0),y(0));for(j in 1..points.lastIndex)lineTo(x(j),y(j))}
                    val area=Path(line).apply{lineTo(x(points.lastIndex),height.toFloat());lineTo(x(0),height.toFloat());close()}
                    p.alpha=255
                    p.shader=LinearGradient(0f,0f,0f,height.toFloat(),(accent and 0xffffff) or 0x60000000,accent and 0xffffff,Shader.TileMode.CLAMP)
                    c.drawPath(area,p)
                    p.shader=null;p.color=accent;p.strokeWidth=dp(2).toFloat();p.style=Paint.Style.STROKE;p.strokeJoin=Paint.Join.ROUND
                    c.drawPath(line,p)
                    p.style=Paint.Style.FILL
                    c.drawCircle(x(points.lastIndex),y(points.lastIndex),dp(3).toFloat(),p)
                }
            },8,dp(80))
            txt(t("Последние результаты","Соңғы нәтижелер"),13,muted)
            row().apply{
                data.take(8).reversed().forEach{m->
                    val value=when(m.result()){1->"W";-1->"L";else->"D"}
                    val tint=when(m.result()){1->accent;-1->if(light)color("B13430") else color("FF9D93");else->muted}
                    val badge=pill(value,(tint and 0xffffff) or 0x1F000000,tint).apply{
                        setPadding(0,0,0,0)
                        contentDescription=m["map"]+" "+m["us"]+" : "+m["them"]
                        setOnClickListener{toast(contentDescription.toString())}
                    }
                    add(badge,4,dp(34))
                }
                if(data.size<8)add(Space(context),0,dp(1),(8-data.size).toFloat())
            }
        }
        section(this,t("Победы по картам","Карта бойынша жеңістер"))
        data.groupBy{it["map"]}.toList().sortedByDescending{it.second.size}.forEach{(map,items)->
            val w=items.count{it.result()>0}
            val pct=w.toFloat()/items.size
            val index=maps.indexOf(map)
            val content:LinearLayout.()->Unit={
                row().apply{
                    txt(map,17,Color.WHITE,true)
                    addView(pill("$w / "+items.size+"    ·    "+(100*pct).roundToInt()+"%",0xd9101217.toInt(),lime))
                }
                add(strip(pct,lime,0x8c141720.toInt()),10,dp(5))
            }
            if(index>=0)scene(this,index+1,74,content) else card(ink,body=content)
        }
        txt(t("История матчей","Матчтар тарихы"),17,fg,true)
        add(RecyclerView(context).apply{layoutManager=LinearLayoutManager(context);isNestedScrollingEnabled=false;adapter=MatchAdapter(this@draw,data)})
    }}
}
class MatchAdapter(val a:Main,val rows:List<Entry>):RecyclerView.Adapter<MatchAdapter.Holder>(){
    class Holder(val box:LinearLayout):RecyclerView.ViewHolder(box)
    override fun getItemCount()=rows.size
    override fun onCreateViewHolder(parent:ViewGroup,type:Int)=Holder(a.column().apply{layoutParams=RecyclerView.LayoutParams(F,W)})
    override fun onBindViewHolder(holder:Holder,j:Int){
        val m=rows[j]
        with(a){
            holder.box.removeAllViews()
            holder.box.card(tile,{
                val d=AlertDialog.Builder(a).setTitle(m["map"]+"   "+m["us"]+" : "+m["them"]).setMessage(m["date"]+"\nK / D / A     "+m["k"]+" / "+m["d"]+" / "+m["a"]+"\nHS   "+m["hs"]+"\n"+m["note"]).setNegativeButton("OK",null)
                if(m.id>0)d.setPositiveButton(t("Изменить","Өзгерту")){_,_->edit("match",m.id)}
                d.show()
            }){
                row().apply{
                    txt(m["map"],16,fg,true)
                    txt(m["us"]+" : "+m["them"],16,when(m.result()){1->accent;-1->if(light)Color.RED else color("FF938C");else->muted},true).gravity=Gravity.END
                }
                txt(m["date"]+"    ·    K/D/A   "+m["k"]+"/"+m["d"]+"/"+m["a"],13,muted)
            }
        }
    }
}
