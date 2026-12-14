package kz.fraglab

import android.graphics.*
import android.os.*
import android.view.*
import android.widget.*
import androidx.appcompat.app.AlertDialog
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

class Home:Page(){
    private var offset=0L
    private val pageCallbacks=Handler(Looper.getMainLooper())
    override fun onPause(){pageCallbacks.removeCallbacksAndMessages(null);super.onPause()}
    override fun Main.draw(b:LinearLayout){with(b){
        pageCallbacks.removeCallbacksAndMessages(null)
        val plan=program()
        prepare(plan)
        finishWorkout(plan)
        val running=deadline()!=0L
        val paused=!running && seconds(plan)<plan.duration*60
        row().apply{
            txt(t("Привет, ","Сәлем, ")+nick+"!",23,fg,true).apply{
                maxLines=1;ellipsize=android.text.TextUtils.TruncateAt.END
            }
            addView(pill("🔥  "+streak()+t(" дн."," күн"),if(light)color("FFE8D7") else color("33241F"),if(light)color("963500") else color("FFAA6F")))
        }
        val hero=scene(this,0,165){
            txt(if(running)t("ИДЁТ ТРЕНИРОВКА","ЖАТТЫҒУ БАСТАЛДЫ") else if(paused)t("НА ПАУЗЕ","КІДІРІС") else t("ПЛАН НА СЕГОДНЯ","БҮГІНГІ ЖОСПАР"),11,lime,true).letterSpacing=.09f
            val headline=txt(if(plan.key.startsWith("p"))t("Разминка","Қыздыру") else plan.title,26,Color.WHITE,true)
            headline.maxLines=2;headline.ellipsize=android.text.TextUtils.TruncateAt.END
            headline.layoutParams=LinearLayout.LayoutParams(dp(175),W)
            headline.setShadowLayer(6f,0f,1f,Color.BLACK)
            val detail=txt("",14,color("E2DFEB")).apply{
                layoutParams=LinearLayout.LayoutParams(dp(172),W)
                maxLines=1;ellipsize=android.text.TextUtils.TruncateAt.END
            }
            fun counter(){
                val left=seconds(plan)
                if(running&&left<=0){
                    pageCallbacks.post{if(isResumed)refresh()}
                    return
                }
                detail.text=if(paused||running)left.clockText()+"   /   "+plan.steps[plan.stage(left)].title
                    else plan.duration.toString()+" мин   ·   "+plan.steps.size+t(when(plan.steps.size){1->" этап";5->" этапов";else->" этапа"}," кезең")
                if(running)pageCallbacks.postDelayed({if(isResumed)counter()},500)
            }
            counter()
            addView(pill(if(running)t("К таймеру  →","Таймерге  →") else if(paused)t("▶   Продолжить","▶   Жалғастыру") else t("▶   Начать","▶   Бастау"),lime,ink,14),
                LinearLayout.LayoutParams(W,dp(42)).apply{topMargin=dp(15)})
        }
        hero.setOnClickListener{
            if(!running)startWorkout(plan)
            go(2)
        }
        row().apply{
            add(shortcut(t("Тест реакции","Реакция сынағы"),R.drawable.quick_reaction,if(light)color("7145C4") else purple){push(Reaction())})
            add(shortcut(t("Добавить матч","Матч қосу"),R.drawable.quick_add,accent){edit("match")},10)
        }
        week(this)
        section(this,t("Сообщество","Қауымдастық"),t("Мои заявки  ›","Өтінімдерім  ›")){applications()}
        communityTiles(this)
        val games=db.all("match").sortedByDescending{it["date"]}
        val online=games.isEmpty()
        val cached=face()
        val recent=if(online)cached.rows.take(20) else games.take(20)
        section(this,if(online)"FACEIT" else t("Последние матчи","Соңғы матчтар"),t("Статистика  ›","Статистика  ›")){
            set("statsMode",if(online)"face" else "local");go(3)
        }
        card(tile,{set("statsMode",if(online)"face" else "local");go(3)}){
            if(online)row().apply{
                txt(cached.name,15,if(light)ink else orange,true)
                txt(cached.elo+" ELO",16,fg,true).gravity=Gravity.END
            }else{
                val game=games.first()
                txt(game["map"]+"     "+game["us"]+" : "+game["them"]+"    ·    "+game["date"],15,fg,true)
            }
            metricsIn(this,recent)
        }
    }}

    private fun Main.week(b:LinearLayout){with(b){
        val today=LocalDate.now()
        val end=today.minusWeeks(offset)
        val dates=(6 downTo 0).map{end.minusDays(it.toLong())}
        val sessions=history().groupBy{it["date"]}
        val recorded=(db.all("match")+db.all("reaction")).map{it["date"]}.toSet()
        val goal=str("goal","15").toInt()
        val days=t("Пн Вт Ср Чт Пт Сб Вс","Дс Сс Ср Бс Жм Сб Жс").split(" ")
        val format=DateTimeFormatter.ofPattern("dd.MM")
        card{
            val head=row()
            head.txt(if(offset==0L)t("Активность","Белсенділік") else dates.first().format(format)+" – "+end.format(format),17,fg,true)
            fun arrow(symbol:String,delta:Long){
                head.addView(TextView(context).apply{
                    text=symbol;textSize=24f;gravity=17
                    isEnabled=offset+delta>=0;setTextColor(if(isEnabled)fg else muted)
                    alpha=if(isEnabled)1f else .4f
                    contentDescription=if(delta>0)t("Предыдущая неделя","Өткен апта") else t("Следующая неделя","Келесі апта")
                    setOnClickListener{offset+=delta;refresh()}
                },dp(38),dp(38))
            }
            arrow("‹",1);arrow("›",-1)
            fun minutes(date:LocalDate)=sessions[date.toString()].orEmpty().sumOf{it.num("mins")}
            val track=if(light)color("E6E9F0") else color("363945")
            row().apply{
                dates.forEach{date->
                    val cell=column();add(cell,0)
                    val now=date==today
                    val mins=minutes(date)
                    val day=days[date.dayOfWeek.value-1]
                    cell.txt(day,12,if(now)accent else muted,true).gravity=17
                    val number=object:androidx.appcompat.widget.AppCompatTextView(context){
                        val pen=Paint(Paint.ANTI_ALIAS_FLAG)
                        override fun onDraw(c:Canvas){
                            val r=minOf(width,height)*.43f
                            val x=width/2f;val y=height/2f
                            pen.style=Paint.Style.FILL;pen.color=if(now)lime else track
                            c.drawCircle(x,y,r,pen)
                            if(mins>0){
                                pen.style=Paint.Style.STROKE;pen.strokeWidth=dp(3).toFloat()
                                pen.strokeCap=Paint.Cap.ROUND;pen.color=if(now)color("7761BD") else accent
                                c.drawArc(x-r,y-r,x+r,y+r,-90f,360f*(mins.toFloat()/goal).coerceAtMost(1f),false,pen)
                            }
                            if(date.toString() in recorded){
                                pen.style=Paint.Style.FILL;pen.color=if(now)ink else purple
                                c.drawCircle(x,y+r*.73f,dp(2).toFloat(),pen)
                            }
                            super.onDraw(c)
                        }
                    }.apply{
                        text=date.dayOfMonth.toString();textSize=13f;gravity=17;setTypeface(null,Typeface.BOLD)
                        setTextColor(if(now)ink else fg);setPadding(0,0,0,0)
                    }
                    cell.add(number,2,dp(40))
                    cell.contentDescription=date.format(format)+" · $mins мин"
                    cell.setOnClickListener{dayReport(date)}
                }
            }
            val current=if(offset==0L)minutes(today) else dates.sumOf{minutes(it)}
            val target=if(offset==0L)goal else goal*7
            row().apply{
                txt(if(offset==0L)t("Цель дня","Күндік мақсат") else t("За неделю","Апта бойы"),13,muted)
                txt("$current / $target мин",14,accent,true).gravity=Gravity.END
            }
            add(strip(current.toFloat()/target,accent,track),9,dp(6))
        }
    }}
    private fun Main.dayReport(date:LocalDate){
        val key=date.toString()
        val sessions=history().filter{it["date"]==key}
        val matches=db.all("match").filter{it["date"]==key}
        val reaction=db.all("reaction").filter{it["date"]==key}
        val lines=buildList{
            sessions.forEach{add(it["name"]+"   ·   "+it["mins"]+" мин   ·   +50 XP")}
            matches.forEach{add(it["map"]+"    "+it["us"]+" : "+it["them"])}
            reaction.minOfOrNull{it.num("ms")}?.let{add(t("Лучшая реакция","Үздік реакция")+"   $it мс")}
        }
        AlertDialog.Builder(this).setTitle(date.format(DateTimeFormatter.ofPattern("dd.MM.yyyy",Locale.ROOT)))
            .setMessage(lines.joinToString("\n\n").ifEmpty{t("За этот день записей нет","Бұл күні жазбалар жоқ")})
            .setPositiveButton(t("Закрыть","Жабу"),null).show()
    }
}
