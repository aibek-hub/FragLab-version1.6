package kz.fraglab
import android.graphics.*
import android.os.*
import android.view.*
import android.widget.*
import androidx.appcompat.app.AlertDialog
import org.json.JSONObject
import java.time.LocalDate

data class Step(val title:String,val minutes:Int)
data class Plan(val key:String,val title:String,val steps:List<Step>){
    val duration get()=steps.sumOf{it.minutes}
}
class Reaction:Page(){
    private val pageCallbacks=Handler(Looper.getMainLooper())
    override fun onPause(){pageCallbacks.removeCallbacksAndMessages(null);super.onPause()}
    override fun Main.draw(b:LinearLayout){with(b){
        pageCallbacks.removeCallbacksAndMessages(null)
        val results=db.all("reaction")
        val last=results.firstOrNull()
        val best=results.minOfOrNull{it.num("ms")}
        bar(this,t("Тест реакции","Реакция сынағы"),t("Правила","Ереже")){
            AlertDialog.Builder(this@draw).setTitle(t("Как играть","Ойын тәртібі"))
                .setMessage(t("Дождись появления круга и коснись его. Всего пять попыток. Касания мимо круга снижают точность. Результат — среднее время пяти попаданий.","Шеңбер пайда болғанда оны бас. Бес рет дәл тигіз. Бос аймақты түртсең, дәлдік төмендейді. Нәтиже бес сәтті әрекеттің орташа уақытын көрсетеді."))
                .setPositiveButton("OK",null).show()
        }
        val progress=row()
        val marks=List(5){View(context).also{v->progress.add(v,5,dp(6))}}
        val status=txt("",14,muted,true).apply{gravity=17}
        val board=Panel(context,20).apply{background=shape(tile,dp(20));clipToOutline=true}
        add(board,7,dp(287))
        val summary=column().apply{gravity=17;pad(15)}
        board.addView(summary,F,F)
        val dot=View(context).apply{background=shape(lime,dp(30));visibility=View.GONE;contentDescription=t("Цель","Нысана")}
        board.addView(dot,dp(54),dp(54))
        var active=false
        var hits=0
        var misses=0
        var total=0L
        var shown=0L
        fun score(){
            marks.forEachIndexed{i,v->v.background=shape(if(i<hits)accent else if(light)color("D4D9E4") else color("353846"),dp(4))}
            status.text="$hits / 5    ·    "+t("Промахи","Қателер")+"   "+misses
        }
        fun spawn(){
            pageCallbacks.postDelayed({
                if(!active||!isResumed)return@postDelayed
                dot.x=(dp(5)..(board.width-dp(59)).coerceAtLeast(dp(5))).random().toFloat()
                dot.y=(dp(5)..(board.height-dp(59)).coerceAtLeast(dp(5))).random().toFloat()
                dot.visibility=View.VISIBLE;shown=SystemClock.elapsedRealtime()
            },(450L..1400L).random())
        }
        board.setOnClickListener{if(active){misses++;score()}}
        dot.setOnClickListener{
            if(!active || dot.visibility!=View.VISIBLE)return@setOnClickListener
            dot.visibility=View.GONE;total+=SystemClock.elapsedRealtime()-shown;hits++;score()
            if(hits==5){
                active=false
                db.save("reaction",JSONObject().put("date",LocalDate.now()).put("ms",total/5).put("accuracy",500/(5+misses)))
                refresh()
            }else spawn()
        }
        if(last==null){
            score()
            summary.addView(View(context).apply{background=shape(lime,dp(30))},dp(54),dp(54))
            summary.txt(t("Поймай 5 кругов","5 шеңберді бас"),21,fg,true).gravity=17
            summary.txt(t("Нажимай на круг, как только он появится","Шеңбер көрінген бойда бас"),14,muted).gravity=17
        }else{
            marks.forEach{it.background=shape(accent,dp(4))}
            status.text=t("Последняя попытка","Соңғы нәтиже")+"   ·   "+last["date"]
            val record=results.size>1 && last.num("ms")<results.drop(1).minOf{it.num("ms")}
            summary.txt(if(record)t("★  ЛИЧНЫЙ РЕКОРД","★  ЖАҢА РЕКОРД") else t("СРЕДНЕЕ ВРЕМЯ","ОРТАША УАҚЫТ"),12,accent,true).apply{gravity=17;letterSpacing=.1f}
            summary.txt(last["ms"]+" мс",40,fg,true).gravity=17
            summary.txt(t("Точность","Дәлдік")+"   "+last["accuracy"]+"%",16,fg,true).gravity=17
            summary.txt(t("Рекорд","Рекорд")+"   ·   $best мс",14,muted).gravity=17
        }
        val button=action(if(last==null)t("Начать тест","Сынақты бастау") else t("Повторить","Қайталау"),true){}
        fun start(){
            active=true;score()
            summary.visibility=View.GONE
            button.text=t("Остановить","Тоқтату")
            spawn()
        }
        button.setOnClickListener{if(active){active=false;refresh()}else start()}
        if(last==null)summary.setOnClickListener{if(!active)start()}
        if(results.isNotEmpty()){
            section(this,t("История","Тарих"),t("Последние","Соңғы")+" "+minOf(10,results.size))
            results.take(10).forEach{e->
                row().apply{
                    txt(e["date"],13,muted)
                    txt(e["ms"]+" мс",15,if(e.num("ms")==best)accent else fg,true).gravity=17
                    txt(e["accuracy"]+"%",14,fg,true).gravity=Gravity.END
                }
            }
        }
    }}
}
