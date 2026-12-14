package kz.fraglab

import android.graphics.*
import android.os.*
import android.view.*
import android.widget.*
import androidx.appcompat.app.AlertDialog

private class Dial(val host:Base):View(host){
    private val paint=Paint(Paint.ANTI_ALIAS_FLAG)
    var fraction=0f
    override fun onDraw(c:Canvas){
        val half=width/2f
        val r=half-host.dp(7)
        val sweep=360f*fraction.coerceIn(0f,1f)
        paint.style=Paint.Style.STROKE;paint.strokeWidth=host.dp(8).toFloat()
        paint.color=if(host.light)color("E3E8ED") else color("313542")
        c.drawCircle(half,half,r,paint)
        paint.color=host.accent;paint.strokeCap=Paint.Cap.ROUND
        c.drawArc(half-r,half-r,half+r,half+r,-90f,sweep,false,paint)
        paint.strokeWidth=host.dp(1).toFloat()
        for(i in 0 until 60){
            paint.color=if(i%5==0)host.muted else if(host.light)color("D8DAE3") else color("3C404C")
            val y=host.dp(17).toFloat()
            c.drawLine(half,y,half,y+host.dp(if(i%5==0)6 else 2),paint)
            c.rotate(6f,half,half)
        }
    }
}
class Training:Page(){
    private val pageCallbacks=Handler(Looper.getMainLooper())
    override fun onPause(){box.keepScreenOn=false;pageCallbacks.removeCallbacksAndMessages(null);super.onPause()}
    override fun Main.draw(b:LinearLayout){with(b){
        pageCallbacks.removeCallbacksAndMessages(null)
        val list=programs()
        val plan=list.firstOrNull{it.key==str("plan","p15")}?:list[1]
        prepare(plan)
        finishWorkout(plan)
        val running=deadline()!=0L
        val active=running||seconds(plan)<plan.duration*60
        fun change(block:()->Unit){
            if(!active){block();return}
            if(deadline()!=0L && finishWorkout(plan)){block();return}
            AlertDialog.Builder(this@draw)
                .setMessage(t("Сбросить текущую разминку? Время незавершённой тренировки не попадёт в историю.","Қазіргі қыздыруды тоқтатасыз ба? Аяқталмаған жаттығу тарихқа жазылмайды."))
                .setNegativeButton(t("Отмена","Бас тарту"),null)
                .setPositiveButton(t("Сбросить","Ысыру")){_,_->resetWorkout(plan);block()}.show()
        }
        section(this,labels[2],t("+ Программа","+ Бағдарлама")){change{edit("plan")}}
        val selected=list.indexOf(plan)
        val choices=listOf("5 мин","15 мин","30 мин",t("Свои","Жеке"))
        segments(this,choices,if(selected>2)-1 else selected){i->
            fun pick(p:Plan){if(plan!=p)change{set("plan",p.key);resetWorkout(p);refresh()}}
            when{
                i<3->pick(list[i])
                list.size==3->change{edit("plan")}
                else->choose(choices[3],list.drop(3).map{it.title}){pick(list[it+3])}
            }
        }
        if(selected>2)section(this,plan.title,t("Изменить","Өзгерту")){change{edit("plan",plan.key.toLong())}}
        val dial=Dial(this@draw)
        val circle=FrameLayout(context)
        val size=dp(if(resources.configuration.screenWidthDp<345)195 else 220)
        addView(circle,LinearLayout.LayoutParams(size,size).apply{gravity=Gravity.CENTER_HORIZONTAL;topMargin=dp(16)})
        circle.addView(dial,F,F)
        val center=column().apply{gravity=17}
        circle.addView(center,F,F)
        val phase=center.txt("",12,accent,true).apply{gravity=17;letterSpacing=.08f}
        val clock=center.txt("",40,fg,true).apply{gravity=17;typeface=Typeface.create("sans-serif-medium",Typeface.NORMAL);setSingleLine();setAutoSizeTextTypeUniformWithConfiguration(19,40,1,android.util.TypedValue.COMPLEX_UNIT_SP);height=dp(54)}
        val stage=center.txt("",14,muted,true).apply{gravity=17;maxLines=1;ellipsize=android.text.TextUtils.TruncateAt.END;setPadding(dp(28),0,dp(28),0)}
        row().apply{
            action(if(running)t("Ⅱ   Пауза","Ⅱ   Кідірту") else if(active)t("▶   Продолжить","▶   Жалғастыру") else t("▶   Начать","▶   Бастау"),true){
                if(running){
                    val remaining=seconds(plan)
                    if(remaining==0)finishWorkout(plan)
                    else prefs.edit().putString("left",remaining.toString()).putString("end","0").apply()
                }else startWorkout(plan)
                refresh()
            }
            action(t("Сбросить","Ысыру")){change{refresh()}}
        }
        val hint=txt("",14,muted)
        val adapter=Steps(this@draw,plan.steps)
        val phases=ListView(context).apply{
            this.adapter=adapter
            divider=null;isVerticalScrollBarEnabled=false
            setOnItemClickListener{_,_,i,_->
                val step=plan.steps[i]
                AlertDialog.Builder(this@draw).setTitle(step.title+"   ·   "+step.minutes+" мин")
                    .setMessage(exercise(plan,i)).setPositiveButton("OK",null).show()
            }
        }
        add(phases,9,dp(52*plan.steps.size))
        add(shortcut(t("Тест реакции","Реакция сынағы"),R.drawable.quick_reaction,if(light)color("784ACA") else purple){push(Reaction())})
        section(this,t("История","Тарих"),history().sumOf{it.num("mins")}.toString()+" мин")
        val log=history().take(15)
        if(log.isEmpty())txt(t("Заверши разминку, чтобы получить 50 XP.","50 XP алу үшін қыздыруды аяқта."),14,muted)
        log.forEach{entry->
            row().apply{
                txt(entry["name"]+"   ·   "+entry["date"],14,fg)
                addView(pill(entry["mins"]+" мин",tile,accent))
            }
        }
        fun tick(){
            if(!isResumed)return
            val left=seconds(plan)
            box.keepScreenOn=running && left>0 && flag("awake")
            if(left<=0){
                if(finishWorkout(plan)&&flag("chime"))runCatching{
                    val tone=android.media.ToneGenerator(android.media.AudioManager.STREAM_MUSIC,55)
                    tone.startTone(android.media.ToneGenerator.TONE_PROP_ACK,400)
                    Handler(Looper.getMainLooper()).postDelayed({tone.release()},600)
                }
                if(deadline()==0L)resetWorkout(plan)
                refresh()
                return
            }
            val index=plan.stage(left)
            clock.text=left.clockText()
            dial.fraction=left/(plan.duration*60f);dial.invalidate()
            if(adapter.current!=index){
                phase.text=t("ЭТАП ","КЕЗЕҢ ")+(index+1)+" / "+plan.steps.size
                stage.text=plan.steps[index].title
                hint.text=exercise(plan,index)
                adapter.current=index;adapter.notifyDataSetChanged()
            }
            if(running)pageCallbacks.postDelayed({tick()},350)
        }
        pageCallbacks.post{tick()}
    }}
}
class Steps(val a:Main,val data:List<Step>):BaseAdapter(){
    var current=-1
    override fun getCount()=data.size
    override fun getItem(j:Int)=data[j]
    override fun getItemId(j:Int)=j.toLong()
    override fun getView(j:Int,v:View?,p:ViewGroup):View=with(a){
        val holder=LinearLayout(a)
        holder.gravity=Gravity.CENTER_VERTICAL
        holder.layoutParams=AbsListView.LayoutParams(F,dp(52))
        holder.background=shape(if(current==j)tile else bg,dp(14))
        holder.setPadding(dp(9),0,dp(12),0)
        holder.addView(pill(if(j<current)"✓" else (j+1).toString(),if(j==current)lime else bg,if(j==current)ink else muted).apply{setPadding(0,0,0,0)},dp(32),dp(32))
        holder.txt(data[j].title,15,if(j==current)accent else fg,true).apply{maxLines=1;ellipsize=android.text.TextUtils.TruncateAt.END}
        holder.addView(pill(data[j].minutes.toString()+" мин",Color.TRANSPARENT,muted))
        holder
    }
}
