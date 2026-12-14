package kz.fraglab
import android.content.*
import android.graphics.*
import android.view.*
import android.widget.*
import androidx.appcompat.app.AlertDialog
import org.json.*

class Profile:Page(){
    init{arguments=android.os.Bundle()}
    override fun Main.draw(b:LinearLayout){with(b){
        val sessions=history()
        val xp=sessions.size*50
        val wins=db.all("match").count{it.result()>0}
        row().apply{
            txt(t("Мой профиль","Менің профилім"),20,fg,true)
            val settings=TextView(context).apply{
                text="⚙  "+t("Настройки","Баптаулар")
                gravity=17;textSize=14f;setTextColor(accent)
                setOnClickListener{push(SettingsPage())}
            }
            addView(settings,W,dp(44))
        }
        playerHeader(this,playerArt(),str("avatar","⚡")){edit("profile")}
        row().apply{
            txt(nick,26,fg,true).apply{maxLines=2;ellipsize=android.text.TextUtils.TruncateAt.END}
            val level=TextView(context).apply{
                text="LVL  "+(1+xp/250);textSize=14f;setTextColor(ink);setTypeface(null,Typeface.BOLD)
                background=shape(purple,dp(10));setPadding(dp(12),dp(6),dp(12),dp(6))
            }
            addView(level)
        }
        txt("CS2   /   "+str("rank","Silver")+"   ·   $xp XP",14,muted,true)
        val progress=ProgressBar(context,null,android.R.attr.progressBarStyleHorizontal).apply{
            max=250;progress=xp%250
            progressTintList=android.content.res.ColorStateList.valueOf(accent)
            progressBackgroundTintList=android.content.res.ColorStateList.valueOf(tile)
            scaleY=1.8f
        }
        add(progress,3,dp(14))
        txt(t("До следующего уровня","Келесі деңгейге дейін")+"   "+(250-xp%250)+" XP",12,muted)
        card{
            row().apply{
                fun metric(label:String,value:Int){
                    val cell=column();add(cell,2)
                    cell.txt(value.toString(),21,accent,true).gravity=17
                    cell.txt(label,12,muted).gravity=17
                }
                metric(t("Тренировки","Жаттығу"),sessions.size)
                metric(t("Минуты","Минут"),sessions.sumOf{it.num("mins")})
                metric(t("Победы","Жеңіс"),wins)
                metric(t("Дней подряд","Күн қатарынан"),streak())
            }
        }
        if(account.isBlank())action(t("Вход и регистрация","Кіру және тіркелу")){authenticate()}
        else if(!flag("hideIdentity"))txt(str("identity"),13,muted)
        communityTiles(this)
        row().apply{
            action(t("Мои заявки","Өтінімдерім")){applications()}
            action(t("Модерация","Модерация")){push(Staff())}
        }
        val section=arguments?.getInt("section")?:0
        tabs(this,listOf(t("Награды","Жетістіктер"),t("Прицелы","Көздеуіштер"),t("Сохранено","Сақталған")),section,accent){i->
            requireArguments().putInt("section",i);refresh()
        }
        if(section==0){
        card{
            val badges=listOf(t("Первая тренировка","Алғашқы жаттығу") to sessions.isNotEmpty(),
                t("7 дней подряд","7 күн қатарынан") to (streak()>=7),
                t("Реакция быстрее 250 мс","Реакция 250 мс-тан жылдам") to db.all("reaction").any{it.num("ms")<250},
                t("10 побед","10 жеңіс") to (wins>=10),
                t("50 тренировок","50 жаттығу") to (sessions.size>=50),
                t("5 карт","5 карта") to maps.all{flag("seen$it")})
            badges.forEachIndexed{j,(_,ok)->if(ok)set("badge$j",true)}
            val count=badges.indices.count{flag("badge$it")}
            txt(t("Достижения","Жетістіктер")+"    $count / "+badges.size,17,fg,true)
            badges.forEachIndexed{j,(s,_)->
                    val earned=flag("badge$j")
                    txt((if(earned)"★    " else "☆    ")+s,15,if(earned)accent else muted)
                }
        }
        }else if(section==1){
        txt(t("Перекрестия","Көздеуіштер"),18,fg,true)
        action(t("+ Добавить код CS2","+ CS2 кодын қосу"),true){edit("cross")}
        db.all("cross").forEach{e->
            card{
                txt(e["name"],17,fg,true)
                add(object:View(context){
                    override fun onDraw(c:Canvas){
                        c.drawColor(ink);val p=Paint();p.color=color(e["color"]);p.strokeWidth=dp(2).toFloat()
                        c.translate(width/2f,height/2f)
                        repeat(4){c.drawLine(dp(e.num("gap")).toFloat(),0f,dp(e.num("gap")+11).toFloat(),0f,p);c.rotate(90f)}
                    }
                },8,dp(76))
                txt(e["code"],13,muted)
                action(t("Копировать","Көшіру")){getSystemService(ClipboardManager::class.java).setPrimaryClip(ClipData.newPlainText("CS2",e["code"]));toast("✓")}
                row().apply{
                    action(t("Поделиться","Бөлісу")){share(e["code"])}
                    action(t("Изменить","Өзгерту")){edit("cross",e.id)}
                }
            }
        }
        }else{
        txt(t("Сохранённые анкеты","Сақталған сауалнамалар"),18,fg,true)
        val saved=db.all("saved")
        if(saved.isEmpty())txt(t("Здесь появятся тренеры и команды","Мұнда жаттықтырушылар мен командалар көрсетіледі"),14,muted)
        saved.forEach{e->card{txt(e["name"]+" · "+e["city"]);action(t("Подробнее","Толығырақ")){details(e)};action(t("Убрать","Алып тастау")){db.delete(e.id);refresh()}}}
        }
    }}
}
