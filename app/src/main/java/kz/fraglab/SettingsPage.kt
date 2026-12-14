package kz.fraglab

import android.widget.*
import android.view.*
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.widget.SwitchCompat
import android.content.res.ColorStateList

class SettingsPage:Page(){
    override fun Main.draw(b:LinearLayout){with(b){
        bar(this,t("Настройки","Баптаулар"),"v1.6") {toast("FragLab  •  CS2  /  KZ")}
        fun section(s:String){txt(s.uppercase(),12,accent,true).apply{letterSpacing=.09f;setPadding(dp(4),dp(13),0,0)}}
        fun LinearLayout.line(label:String,detail:String="",click:()->Unit){
            row().apply{
                minimumHeight=dp(49)
                val labelsBox=column();add(labelsBox)
                labelsBox.txt(label,16,fg,true)
                if(detail.isNotEmpty())labelsBox.txt(detail,13,muted)
                addView(TextView(context).apply{text="›";textSize=24f;setTextColor(accent);gravity=17},dp(28),W)
                setOnClickListener{click()}
            }
        }
        fun LinearLayout.toggle(key:String,label:String,detail:String="",restart:Boolean=false){
            row().apply{
                minimumHeight=dp(51)
                val col=column();add(col)
                col.txt(label,15,fg,true)
                if(detail.isNotBlank())col.txt(detail,13,muted)
                val sw=SwitchCompat(context).apply{
                    isChecked=flag(key);contentDescription=label
                    thumbTintList=ColorStateList(arrayOf(intArrayOf(android.R.attr.state_checked),intArrayOf()),intArrayOf(accent,muted))
                    setOnCheckedChangeListener{_,value->set(key,value);if(restart)recreate()}
                }
                addView(sw);setOnClickListener{sw.toggle()}
            }
        }
        card(if(light)color("E9E4FF") else color("292140")){
            txt("FRAGLAB    /    CS2",12,if(light)ink else purple,true).letterSpacing=.13f
            line(nick,str("rank","Silver")+"   ·   "+t("Изменить профиль","Профильді өзгерту")){edit("profile")}
        }
        section(t("Интерфейс","Интерфейс"))
        card{
            line(t("Язык","Тіл"),t("Русский","Қазақша")){choose(t("Язык","Тіл"),listOf("Русский","Қазақша")){set("kk",it==1);recreate()}}
            toggle("light",t("Светлая тема","Жарық тақырып"),restart=true)
            toggle("hideExamples",t("Скрыть демоанкеты","Үлгі профильдерді жасыру"),t("В каталоге останутся одобренные профили","Каталогта мақұлданған профильдер ғана қалады"))
        }
        section(t("Тренировки","Жаттығулар"))
        card{
            line(t("Цель на день","Күндік мақсат"),str("goal","15")+" мин"){
                val minutes=listOf(5,10,15,20,30,45,60,90)
                choose(t("Цель на день","Күндік мақсат"),minutes.map{"$it мин"}){set("goal",minutes[it]);refresh()}
            }
            toggle("awake",t("Не гасить экран","Экранды өшірмеу"),t("Пока открыт активный таймер","Таймер жұмыс істеп тұрғанда"))
            toggle("chime",t("Сигнал завершения","Аяқталу сигналы"),t("На экране тренировки","Жаттығу экранында"))
        }
        section(t("Данные и подключение","Деректер және байланыс"))
        card{
            toggle("hideIdentity",t("Скрыть логин в профиле","Профильдегі логинді жасыру"))
            line(t("Сервер и FACEIT","Сервер және FACEIT"),communityHost().ifBlank{t("Не настроено","Бапталмаған")}){edit("network")}
            line(t("Проверить соединение","Байланысты тексеру")){
                communityCall("/list"){toast(if(it.optBoolean("media"))t("Сервер доступен","Сервер қосылды") else t("Обновите сервер","Серверді жаңартыңыз"))}
            }
            line(t("Очистить кэш","Кэшті тазалау"),t("Каталог, фото из сети и FACEIT","Каталог, желіден алынған суреттер және FACEIT")){
                AlertDialog.Builder(this@draw).setMessage(t("Очистить кэш? Ваши записи и черновики сохранятся.","Кэшті тазалайсыз ба? Жазбалар мен нобайлар сақталады."))
                    .setNegativeButton(t("Отмена","Бас тарту"),null).setPositiveButton(t("Очистить","Тазалау")){_,_->
                        set("remote","");set("cache","")
                        cacheDir.listFiles()?.filter{it.name.matches(Regex("art-[0-9a-f]{64}"))}?.forEach{it.delete()}
                        toast(t("Кэш очищен","Кэш тазаланды"))
                    }.show()
            }
        }
        action(if(account.isBlank())t("Войти","Кіру") else t("Выйти из аккаунта","Аккаунттан шығу")){authenticate()}
    }}
}
