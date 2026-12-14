package kz.fraglab

import org.json.JSONObject
import java.time.*
import java.util.Locale

fun Base.programs():List<Plan>{
    val steps=listOf(t("Концентрация","Зейін"),t("Реакция","Реакция"),t("Координация","Үйлесімділік"))
    return listOf(5,15,30).map{n->Plan("p$n","CS2 · $n мин",steps.mapIndexed{j,s->Step(s,n/3+if(j==2)n%3 else 0)})}+
        db.all("plan").map{v->Plan(v.id.toString(),v["name"],(1..5).filter{v.num("m$it")>0}.map{Step(v["s$it"],v.num("m$it"))})}
}
fun Base.program()=programs().let{list->list.find{it.key==str("plan","p15")}?:list[1]}
val Plan.signature get()=key+"-"+steps.joinToString(","){it.minutes.toString()}
fun Base.resetWorkout(plan:Plan){
    prefs.edit().putString("workout",plan.signature).putString("left",(plan.duration*60).toString())
        .putString("end","0").apply()
}
fun Base.prepare(plan:Plan){
    if(str("workout")==plan.signature){
        if(deadline()==0L && seconds(plan)==0)resetWorkout(plan)
        return
    }
    // Import an existing 1.5 countdown even if the language has just changed.
    if(str("workout").isEmpty() && str("activePlan").startsWith("Plan(key="+plan.key+",") && str("mins").toIntOrNull()==plan.duration)
        set("workout",plan.signature)
    else resetWorkout(plan)
}
fun Base.deadline()=str("end").toLongOrNull()?:0L
fun Base.seconds(plan:Plan,now:Long=System.currentTimeMillis()):Int{
    val end=deadline()
    val total=plan.duration*60
    return if(end==0L)(str("left").toIntOrNull()?:total).coerceIn(0,total)
        else ((end-now+999)/1000).coerceIn(0,total.toLong()).toInt()
}
fun Base.startWorkout(plan:Plan){
    prepare(plan)
    if(deadline()==0L)set("end",System.currentTimeMillis()+seconds(plan)*1000L)
}
fun Base.finishWorkout(plan:Plan,now:Long=System.currentTimeMillis()):Boolean{
    val end=deadline()
    if(end==0L||now<end||str("workout")!=plan.signature)return false
    val day=Instant.ofEpochMilli(end).atZone(ZoneId.systemDefault()).toLocalDate()
    val duplicate=history().firstOrNull()?.data?.optLong("finished")==end
    if(!duplicate)db.save("session",JSONObject().put("date",day).put("name",plan.title).put("mins",plan.duration).put("finished",end))
    resetWorkout(plan)
    if(!duplicate)toast(t("Разминка завершена  ·  +50 XP","Қыздыру аяқталды  ·  +50 XP"))
    return !duplicate
}
fun Int.clockText()=String.format(Locale.ROOT,"%02d:%02d",this/60,this%60)
fun Plan.stage(left:Int):Int{
    var elapsed=duration*60-left
    for((j,s) in steps.withIndex()){elapsed-=s.minutes*60;if(elapsed<0)return j}
    return steps.lastIndex
}
fun Base.exercise(plan:Plan,index:Int):String{
    if(!plan.key.startsWith("p"))return plan.steps[index].title
    return when(index){
        0->t("Расслабь плечи. Переводи взгляд с ближней точки на дальнюю и обратно.","Иықты бос ұста. Көзіңді жақын нүктеден алысқа, кейін қайта жақынға аудар.")
        1->t("Пройди тест реакции. Сначала добейся пяти точных касаний подряд.","Реакция сынағынан өт. Алдымен қатарынан бес рет дәл тигіз.")
        else->t("Плавно веди курсор по восьмёрке. Чередуй широкие движения и короткие.","Курсорды сегіздік бойымен баяу жылжыт. Кең және қысқа қимылдарды кезектестір.")
    }
}
