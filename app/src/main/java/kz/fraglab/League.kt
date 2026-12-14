package kz.fraglab
import android.graphics.*
import android.os.Bundle
import android.view.*
import android.widget.*
import android.content.res.ColorStateList
import org.json.JSONObject

fun Base.profileFields(team:Boolean)=listOf(
    "focus" to if(team)t("Открытые роли","Қажетті рөлдер") else t("Специализация","Мамандығы"),
    "schedule" to t("Расписание · Астана","Кесте · Астана"),
    "format" to t("Формат","Формат"),
    "level" to t("Уровень игрока","Ойыншы деңгейі"),
    "pool" to t("Карты","Карталар"),
    "lineup" to if(team)t("Состав","Құрам") else t("План занятия","Сабақ жоспары"),
    "goalText" to if(team)t("Цель сезона","Маусым мақсаты") else t("Результат","Нәтиже")
)
fun Main.demoProfile(team:Boolean,j:Int):Entry{
    fun pick(a:String,b:String,c:String)=listOf(a,b,c)[j]
    val o=JSONObject().put("kind",if(team)"team" else "coach").put("demo",true).put("art",j)
        .put("name",if(team)pick("Alatau Five","Steppe Core","South Stars") else pick("Arman","Dias","Sanzhar"))
        .put("city",cities[j]).put("lang",pick("ҚАЗ / RU","RU","ҚАЗ")).put("lvl",9-j)
        .put("pool",pick("Mirage, Ancient, Inferno","Nuke, Ancient, Mirage","Dust II, Inferno, Mirage"))
        .put("schedule",pick(t("Пн, ср, пт","Дс, ср, жм")+"   20:00 – 22:00",t("Вт, чт","Сс, бс")+"   19:00 – 21:00",t("Сб, вс","Сб, жс")+"   15:00 – 18:00"))
        .put("level",if(team)pick("FACEIT 7–10","FACEIT 6–8","FACEIT 4–7") else pick("FACEIT 4–9","FACEIT 1–5","FACEIT 3–7"))
        .put("years",4-j)
    if(team){
        o.put("matches",90-j*10).put("wins",56-j*8).put("slots",j+1)
            .put("focus",pick(t("Поддержка","Қолдау"),"IGL · Entry","Flex · Support · IGL"))
            .put("format",pick("5×5  ·  Open League","5×5  ·  FACEIT","5×5  ·  Weekend Cup"))
            .put("lineup",pick("Ayan — IGL;Qairat — Entry;Tima — Flex;Nur — Lurker","Adil — Flex;Max — Support;Era — Lurker","Samat — Entry;Akyl — Flex"))
            .put("note",pick(t("Состав из Алматы. Тренируемся три вечера в неделю и вместе разбираем записи игр. Перед вступлением проводим две пробные игры.","Алматыда құрылған командамыз. Аптасына үш кеш жаттығып, ойын жазбаларын бірге талдаймыз. Қабылдау алдында екі сынақ ойынын өткіземіз."),
            t("Играем в любительской лиге. Ищем двух игроков, готовых участвовать в разборах и регулярных тренировках.","Әуесқойлар лигасында ойнаймыз. Ойын талдауына және тұрақты жаттығуларға қатысатын екі ойыншы іздейміз."),
            t("Собираемся по выходным. Подойдёт тем, кто совмещает командную игру с учёбой.","Демалыс күндері жиналамыз. Оқумен қатар командада ойнағысы келетіндерге қолайлы.")))
            .put("goalText",t("Выйти в плей-офф следующего сезона и сыграть на LAN-турнире в Казахстане.","Келесі маусымда плей-оффқа шығып, Қазақстандағы LAN турниріне қатысу."))
            .put("awards",cities[j]+" Cup  ·  2025  ·  "+t("2 место","2-орын")+";Steppe League  ·  2025  ·  Top 8;Qazaq Open  ·  2024  ·  Top 4")
    }else{
        o.put("students",65-j*15).put("lessons",340-j*70).put("price",5000-j*1000)
            .put("format",pick("1 × 1  ·  Discord  ·  60 мин","1 × 1  ·  Discord  ·  45 мин","5 × 1  ·  Discord  ·  90 мин"))
            .put("focus",pick(t("Разбор матчей","Матчтарды талдау"),t("Основы CS2","CS2 негіздері"),t("Командная игра","Командалық ойын")))
            .put("note",pick(t("Разбираю твои матчи по раундам. Вместе находим повторяющиеся ошибки и составляем план на неделю.","Матчтарыңды раунд бойынша талдаймын. Қайталанатын қателерді бірге анықтап, бір аптаға жаттығу жоспарын құрамыз."),
            t("Помогаю новичкам освоить карты, распределить время на разминку и спокойно общаться в команде.","Жаңадан бастағандарға карталарды меңгеруге, жаттығу уақытын бөлуге және командамен тіл табысуға көмектесемін."),
            t("Работаю с готовыми составами. Разбираем общение во время матча и распределение ролей.","Толық құраммен жұмыс істеймін. Матч кезіндегі байланысты және рөлдердің бөлінуін талдаймыз.")))
            .put("lineup",t("Цели и вопросы;Просмотр записи;Практика с обратной связью;Задание на неделю","Мақсат пен сұрақтар;Ойын жазбасын қарау;Тәжірибе және кері байланыс;Апталық тапсырма"))
            .put("goalText",t("Получишь список ошибок с отметками времени и упражнения для самостоятельной работы.","Қателердің уақыты көрсетілген тізім мен жеке жаттығулар аласың."))
            .put("awards","KZ Academy  ·  2025  ·  "+t("Наставник сезона","Маусым тәлімгері")+";"+cities[j]+" Open  ·  2024  ·  Top 4")
    }
    return Entry(0,o)
}
private var atlas:Bitmap?=null
val Entry.isTeam get()=this["kind"]=="team"||(!data.has("kind")&&data.has("slots")&&!data.has("price"))
fun Main.tone(team:Boolean)=if(team)if(light)color("6C40BD") else color("C5A8FF") else accent
fun Main.cover(e:Entry,banner:Boolean):View{
    val avatar=if(e.isTeam)e["logo"].ifBlank{e["photo"]} else e["photo"].ifBlank{e["logo"]}
    if(!banner && avatar.isNotBlank())return artImage(avatar,small=true)
    if(banner && (avatar.isNotBlank()||e["banner"].isNotBlank())){
        return FrameLayout(this).apply{
            background=shape(if(e.isTeam)color("281944") else color("123524"),dp(20));clipToOutline=true
            if(e["banner"].isNotBlank())addView(artImage(e["banner"]),F,F)
            addView(View(context).apply{background=android.graphics.drawable.GradientDrawable(
                android.graphics.drawable.GradientDrawable.Orientation.LEFT_RIGHT,intArrayOf(0xf0101217.toInt(),0xca101217.toInt(),0x30101217))},F,F)
            if(avatar.isNotBlank()){
                val size=dp(if(resources.configuration.screenWidthDp<365)86 else 106)
                addView(artImage(avatar),FrameLayout.LayoutParams(size,size,Gravity.END or Gravity.CENTER_VERTICAL).apply{marginEnd=dp(12)})
            }
        }
    }
    return object:View(this){
    val paint=Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    val team=e.isTeam
    val idx=e.data.optInt("art",-1)
    val base=if(team)color("221338") else color("11271B")
    val tint=if(team)color("CBAFFF") else lime
    override fun onDraw(c:Canvas){
        val h=height.toFloat();val w=width.toFloat()
        val side=minOf(h,if(banner)w*.49f else w)
        val top=(h-side)/2
        c.drawColor(base)
        if(e.data.optBoolean("demo")&&idx in 0..2){
            val bitmap=atlas?:resources.openRawResource(R.raw.league).use{BitmapFactory.decodeStream(it)}.also{atlas=it}
            val n=bitmap.width/3;val y=if(team)bitmap.height/2 else 0
            c.drawBitmap(bitmap,Rect(idx*n+3,y+3,(idx+1)*n-3,y+bitmap.height/2-3),RectF(w-side,top,w,top+side),paint)
        }else{
            paint.color=tint;paint.textAlign=Paint.Align.CENTER;paint.textSize=side*.4f
            paint.typeface=Typeface.DEFAULT_BOLD
            c.drawText(e["name"].split(" ").filter{it.isNotBlank()}.take(2).joinToString(""){it.take(1)}.uppercase(),w-side/2,h/2+side*.13f,paint)
        }
        if(banner){
            paint.shader=LinearGradient(w-side,0f,w-side*.62f,0f,base,base and 0xffffff,Shader.TileMode.CLAMP)
            c.drawRect(0f,0f,w,h,paint);paint.shader=null
            paint.color=0x14ffffff
            for(i in 0..5){
                val x=w*.44f-i*dp(12)
                c.drawPath(Path().apply{moveTo(x,0f);lineTo(x+dp(4),0f);lineTo(x-h*.4f+dp(4),h);lineTo(x-h*.4f,h);close()},paint)
            }
        }
    }
}.apply{background=shape(tile,dp(if(banner)20 else 14));clipToOutline=true}
}
fun Main.bar(b:LinearLayout,label:String,end:String,onEnd:()->Unit){
    with(b.row()){
        val arrow=TextView(context).apply{text="‹";textSize=30f;gravity=Gravity.CENTER;setTextColor(fg)
            contentDescription=t("Назад","Артқа");setOnClickListener{supportFragmentManager.popBackStack()}}
        addView(arrow,dp(38),dp(46))
        txt(label,17,fg,true)
        val last=TextView(context).apply{text=end;textSize=13f;gravity=Gravity.CENTER;setTextColor(accent);setTypeface(null,Typeface.BOLD)
            setPadding(dp(9),0,dp(9),0);setOnClickListener{onEnd()}}
        addView(last,W,dp(46))
    }
}
fun Main.tabs(b:LinearLayout,options:List<String>,index:Int,tint:Int,select:(Int)->Unit){
    with(b.row()){
        options.forEachIndexed{j,s->
            val col=column();add(col,0)
            col.txt(s,13,if(j==index)tint else muted,true).apply{gravity=17;minHeight=dp(40)}
            col.add(View(context).apply{setBackgroundColor(if(j==index)tint else tile)},0,dp(3))
            col.setOnClickListener{select(j)}
        }
    }
}
fun Main.offer(e:Entry)=if(e.isTeam)t("Мест в составе","Бос орын")+" · "+e["slots"] else "%,d".format(java.util.Locale.US,e.num("price")).replace(',',' ') +t(" ₸ / час"," ₸ / сағ")
fun Main.detailHero(b:LinearLayout,e:Entry){
    val frame=object:FrameLayout(this){
        override fun onMeasure(widthMeasureSpec:Int,heightMeasureSpec:Int){
            super.onMeasure(widthMeasureSpec,heightMeasureSpec)
            getChildAt(0).measure(View.MeasureSpec.makeMeasureSpec(measuredWidth,View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(measuredHeight,View.MeasureSpec.EXACTLY))
        }
    }
    frame.addView(cover(e,true),F,0)
    val content=column().apply{
        pad(16);gravity=Gravity.CENTER_VERTICAL;minimumHeight=dp(172)
        val tag=if(e.isTeam)color("D1B6FF") else lime
        txt("CS2  /  FACEIT "+e["lvl"],12,tag,true).letterSpacing=.08f
        txt(e["name"],if(e["name"].length>13)21 else 26,Color.WHITE,true)
        txt(e["city"]+"  ·  "+e["lang"],13,color("DCDFEA"))
        txt(offer(e),15,tag,true)
    }
    val width=resources.displayMetrics.widthPixels
    frame.addView(content,FrameLayout.LayoutParams(((width-dp(30))*.62f).toInt(),W))
    with(b){add(frame,5)}
}
class Details:Page(){
    override fun Main.draw(b:LinearLayout){with(b){
        val raw=JSONObject(requireArguments().getString("data")!!)
        val demo=requireArguments().getBoolean("demo")
        val e=if(demo&&raw.has("art"))demoProfile(raw.optString("kind")=="team",raw.optInt("art").coerceIn(0,2)) else Entry(0,raw)
        val team=e.isTeam
        val tint=tone(team)
        val tab=requireArguments().getInt("tab")
        val saved=db.all("saved").find{it["name"]==e["name"]&&it["city"]==e["city"]&&it.isTeam==team&&it["contact"]==e["contact"]}
        bar(this,if(team)t("Команда","Команда") else t("Тренер","Жаттықтырушы"),if(saved==null)t("☆  Сохранить","☆  Сақтау") else t("★  Сохранено","★  Сақталды")){
            if(saved==null)db.save("saved",e.data.put("demo",demo)) else db.delete(saved.id)
            refresh()
        }
        detailHero(this,e)
        if(e["photo"].isNotBlank() && e["logo"].isNotBlank())gallery(this,Entry(-1,JSONObject().put(if(e.isTeam)"photo" else "logo",if(e.isTeam)e["photo"] else e["logo"])))
        val win=if(e.num("matches")>0)"%.1f%%".format(100.0*e.num("wins")/e.num("matches")) else "—"
        val stats=if(team)listOf(e["matches"] to t("Матчи","Матчтар"),e["wins"] to t("Победы","Жеңістер"),win to t("Доля побед","Жеңіс үлесі"))
            else listOf(e["years"] to t("Стаж, лет","Өтілі, жыл"),e["students"] to t("Учеников","Оқушылар"),e["lessons"] to t("Занятий","Сабақтар"))
        val strip=row();strip.background=shape(tile,dp(16));strip.pad(9)
        stats.forEachIndexed{j,(value,label)->
            if(j>0)strip.addView(View(context).apply{setBackgroundColor(if(light)0x14000000 else 0x22ffffff)},dp(1),dp(30))
            val col=column();strip.add(col,0)
            col.txt(value.ifBlank{"—"},20,if(j==2)tint else fg,true).gravity=17
            col.txt(label,12,muted).gravity=17
        }
        if(!demo&&e["contact"].isNotBlank())action(t("Написать в Telegram","Telegram-да жазу"),true){open("https://t.me/"+e["contact"].removePrefix("@"))}
        tabs(this,listOf(t("Обзор","Шолу"),if(team)t("Состав","Құрам") else t("Занятие","Сабақ"),t("Достижения","Жетістіктер")),tab,tint){
            requireArguments().putInt("tab",it);refresh()
        }
        fun section(label:String){txt(label,18,fg,true).setPadding(0,dp(9),0,dp(3))}
        val fields=profileFields(team).toMap()
        fun facts(keys:List<String>){
            val items=keys.filter{e[it].isNotBlank()}
            if(items.isEmpty())return
            card{
                items.forEachIndexed{j,k->
                    if(j>0)add(View(context).apply{setBackgroundColor(if(light)0x13000000 else 0x19ffffff)},12,dp(1))
                    val line=row()
                    val icon=object:View(context){
                        val p=Paint(Paint.ANTI_ALIAS_FLAG).apply{
                            style=Paint.Style.STROKE;color=tint;strokeWidth=1.7f;strokeCap=Paint.Cap.ROUND;strokeJoin=Paint.Join.ROUND
                        }
                        override fun onDraw(c:Canvas){
                            c.scale(width/36f,height/36f)
                            c.translate(6f,6f)
                            fun l(x:Int,y:Int,u:Int,v:Int)=c.drawLine(x.toFloat(),y.toFloat(),u.toFloat(),v.toFloat(),p)
                            when(k){
                                "schedule"->{
                                    c.drawRoundRect(3f,5f,21f,21f,3f,3f,p)
                                    l(7,3,7,7);l(17,3,17,7);l(3,10,21,10);l(8,15,10,17);l(10,17,15,13)
                                }
                                "level"->{l(4,19,4,16);l(9,19,9,12);l(14,19,14,8);l(19,19,19,4)}
                                "format"->{c.drawRoundRect(2f,4f,22f,18f,3f,3f,p);l(12,18,12,21);l(8,21,16,21)}
                                else->{c.drawCircle(12f,12f,9f,p);c.drawCircle(12f,12f,5f,p);c.drawPoint(12f,12f,p)}
                            }
                        }
                    }
                    icon.background=shape((tint and 0xffffff) or 0x1c000000,dp(12))
                    line.addView(icon,dp(36),dp(36))
                    val labels=column();line.add(labels,13)
                    labels.txt(fields.getValue(k),12,muted)
                    labels.txt(e[k],15,fg,true)
                }
            }
        }
        when(tab){
            0->{
                section(if(team)t("О команде","Команда туралы") else t("О тренере","Жаттықтырушы туралы"))
                txt(e["note"].ifBlank{t("Описание не указано","Сипаттама жоқ")},15,fg).setLineSpacing(dp(3).toFloat(),1f)
                facts(listOf("focus","schedule","level","format"))
                if(e["pool"].isNotBlank()){
                    section(t("Любимые карты","Таңдаулы карталар"))
                    e["pool"].split(',').filter{it.isNotBlank()}.chunked(3).forEach{group->
                        row().apply{group.forEach{map->txt(map.trim(),14,tint,true).apply{gravity=17;background=shape(tile,dp(12));pad(10)}}}
                    }
                }
                if(team)txt(t("Возраст команды, лет","Команда жасы")+"   ·   "+e["years"].ifBlank{"—"},14,muted)
            }
            1->{
                section(fields.getValue("lineup"))
                val parts=e["lineup"].split(';').map{it.trim()}.filter{it.isNotBlank()}
                if(parts.isEmpty())txt(t("Подробности уточните у автора","Толық мәліметті автордан сұраңыз"),14,muted)
                parts.forEachIndexed{j,s->
                    val r=row();r.background=shape(tile,dp(14));r.pad(10)
                    val marker=TextView(context).apply{
                        text=if(team)s.take(1).uppercase() else (j+1).toString()
                        setTextColor(tint);gravity=17;setTypeface(null,Typeface.BOLD)
                        background=shape((tint and 0xffffff) or 0x24000000,dp(11))
                    }
                    r.addView(marker,dp(36),dp(36))
                    r.txt("  "+s,15,fg,true)
                }
                facts(listOf("goalText","format","schedule"))
            }
            else->{
                section(t("Турниры и награды","Турнирлер мен марапаттар"))
                val entries=e["awards"].split(';').map{it.trim()}.filter{it.isNotEmpty()}
                if(entries.isEmpty())txt(t("Пока нет наград","Әзірше марапат жоқ"),15,muted)
                entries.forEach{award->
                    val parts=award.split("·").map{it.trim()}
                    card{
                        row().apply{
                            val icon=TextView(context).apply{text="🏆";textSize=24f;gravity=17}
                            addView(icon,dp(44),dp(44))
                            val col=column();add(col)
                            col.txt(parts.first(),17,fg,true)
                            if(parts.size>1)col.txt(parts.drop(1).joinToString("   /   "),14,tint,true)
                        }
                    }
                }
            }
        }
        txt(if(demo)t("Демо-профиль · вымышленные данные","Үлгі профиль · деректер ойдан шығарылған") else t("Данные указаны автором анкеты","Мәліметтерді өтінім иесі енгізген"),12,muted).gravity=17
    }}
}
