package kz.fraglab
import android.os.Bundle
import android.widget.*
import java.time.LocalDate
import org.json.JSONObject

val cities=listOf("Алматы","Астана","Шымкент","Қарағанды","Ақтөбе","Атырау","Қызылорда","Павлодар","Өскемен","Ақтау","Тараз","Орал","Қостанай","Семей","Петропавл","Түркістан","Көкшетау","Талдықорған","Жезқазған","Қонаев")
class Editor:Base(){
    private val artwork=JSONObject()
    private var picking=""
    private var busy=false
    private lateinit var previews:LinearLayout
    private val picker=registerForActivityResult(androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia()){uri->
        if(uri!=null && picking in artKeys){
            val name=picking
            busy=true
            renderArt()
            Thread{
                val result=runCatching{importArt(uri,name)}
                runOnUiThread{
                    if(!isDestroyed){
                        busy=false
                        result.onSuccess{artwork.put(name,it)}.onFailure{toast(t("Не удалось открыть фото","Сурет ашылмады"))}
                        renderArt()
                    }
                }
            }.start()
        }
    }
    override fun onSaveInstanceState(out:Bundle){
        out.putString("artwork",artwork.toString());out.putString("picking",picking)
        super.onSaveInstanceState(out)
    }
    private fun renderArt(){with(previews){
        removeAllViews()
        txt(t("Оформление профиля","Профиль көрінісі"),18,fg,true)
        txt(if(busy)t("Обработка…","Өңделуде…") else t("Из галереи · фото 1:1, баннер 5:2","Галереядан · фото 1:1, баннер 5:2"),13,muted)
        val personal=kind=="profile"
        if(personal)playerHeader(this,artwork,fields["avatar"]?.text?.toString()?:str("avatar","⚡"))
        else gallery(this,Entry(0,artwork))
        val keys=if(personal)playerKeys else artKeys
        keys.forEach{k->
            val active=artwork.has(k)
            row().apply{
                action((if(active)"↻  " else "＋  ")+artLabel(k)){
                    picking=k
                    runCatching{picker.launch(androidx.activity.result.PickVisualMediaRequest(androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia.ImageOnly))}.onFailure{toast(t("Нет галереи","Галерея жоқ"))}
                }.isEnabled=!busy
                if(active)action(t("Убрать","Алып тастау")){artwork.remove(k);renderArt()}.isEnabled=!busy
            }
        }
    }}
    val fields=linkedMapOf<String,EditText>()
    val kind by lazy {intent.getStringExtra("kind")!!}
    val key by lazy {intent.getLongExtra("id",0)}
    val original by lazy {db.all(kind).find{it.id==key}?.data?:JSONObject()}
    lateinit var body:LinearLayout
    fun input(k:String,title:String,d:String="",num:Boolean=false,options:List<String>?=null){
        val value=if(kind=="profile"||kind=="network")str(k,d) else original.optString(k,d)
        val e=with(body){field(title,value,num)}
        e.id=1000+fields.size
        if(options!=null){e.isFocusable=false;e.setOnClickListener{choose(title,options){e.setText(options[it]);if(k=="avatar")renderArt()}}}
        fields[k]=e
    }
    override fun onCreate(state:Bundle?){
        super.onCreate(state)
        body=column()
        val wrap=scroll(body);setContentView(wrap);insets(wrap)
        with(body){
            action(t("‹  Отмена","‹  Бас тарту")){finish()}
            when(kind){
                "profile"->{
                    title(t("Профиль игрока","Ойыншы профилі"))
                    val previous=state?.getString("artwork")?.let{JSONObject(it)}?:playerArt()
                    picking=state?.getString("picking").orEmpty()
                    playerKeys.forEach{if(previous.optString(it).isNotBlank())artwork.put(it,previous.getString(it))}
                    previews=column();add(previews);renderArt()
                    input("nick",t("Никнейм","Лақап ат"),"Aibek")
                    input("rank",t("Ранг","Дәреже"),"Silver")
                    input("goal",t("Цель в минутах","Мақсат, минут"),"15",true)
                    input("avatar",t("Значок без фотографии","Фото болмаса көрсетілетін белгі"),"⚡",options=listOf("⚡","🏆","🦅","🐺","🎮"))
                }
                "network"->{
                    title(t("Подключение","Қосылым"))
                    txt(t("Адрес сервера FragLab. Оставьте пустым для автономного режима.","FragLab серверінің мекенжайы. Офлайн режим үшін бос қалдырыңыз."))
                    input("server","HTTPS / http://10.0.2.2:8080")
                    input("faceNick","FACEIT",nick)
                }
                "match"->{
                    title(t("Матч CS2","CS2 матчы"))
                    input("map",t("Карта","Карта"),maps[0],options=maps)
                    input("date",t("Дата","Күні")+" · YYYY-MM-DD",LocalDate.now().toString())
                    listOf("us" to t("Наш счёт","Біздің ұпай"),"them" to t("Соперник","Қарсылас"),"k" to "Kills","d" to "Deaths","a" to "Assists","hs" to "Headshots").forEach{(k,l)->input(k,l,"0",true)}
                    input("note",t("Заметки","Жазбалар"))
                }
                "cross"->{
                    title(t("Перекрестие","Көздеуіш"))
                    input("name",t("Название","Атауы"))
                    input("code",t("Код из CS2","CS2 коды"))
                    input("color",t("Цвет","Түс"),"BAFF43",options=listOf("BAFF43","46DEFF","FF6464","FFFFFF","AD96FF"))
                    input("gap",t("Отступ","Аралық")+" 1–15","4",true)
                }
                "plan"->{
                    title(t("Своя программа","Жеке бағдарлама"))
                    input("name",t("Название","Атауы"))
                    for(j in 1..5){
                        input("s$j",t("Упражнение","Жаттығу")+" $j")
                        input("m$j",t("Минуты","Минут"),"",true)
                    }
                }
                "note"->{title(str("currentMap"));input("note",t("Личная заметка","Жеке жазба"))}
                else->{
                    title(if(kind=="coach")t("Стать тренером","Жаттықтырушы болу") else t("Регистрация команды","Команданы тіркеу"))
                    txt(t("После сохранения откройте «Мои заявки» и отправьте черновик на проверку.","Сақтаған соң «Өтінімдерім» бөлімінен өтінімді тексеруге жіберіңіз."),14,muted)
                    val previous=state?.getString("artwork")?.let{JSONObject(it)}?:original
                    picking=state?.getString("picking").orEmpty()
                    artKeys.forEach{if(previous.optString(it).isNotEmpty())artwork.put(it,previous.getString(it))}
                    card{previews=this;renderArt()}
                    input("name",t("Имя или название","Аты немесе атауы"))
                    input("city",t("Город","Қала"),cities[0],options=cities)
                    input("lang",t("Язык","Тіл"),"RU / ҚАЗ",options=listOf("RU / ҚАЗ","RU","ҚАЗ"))
                    input("lvl","FACEIT 1–10","5",true)
                    if(kind=="coach")input("price",t("Цена за час, ₸","Сағатына, ₸"),"5000",true)
                    else input("slots",t("Свободных мест","Бос орын")+" 1–5","1",true)
                    input("contact","Telegram @username")
                    input("note",if(kind=="coach")t("О себе и занятиях","Өзіңіз және сабақтар туралы") else t("О команде и составе","Команда және құрам туралы"))
                    input("years",if(kind=="coach")t("Стаж тренера, лет","Жаттықтырушы өтілі, жыл") else t("Возраст команды, лет","Команда құрылғанына, жыл"),"0",true)
                    if(kind=="coach"){
                        input("students",t("Учеников","Оқушылар саны"),"0",true)
                        input("lessons",t("Проведено занятий","Өткізілген сабақтар"),"0",true)
                    }else{
                        input("matches",t("Матчей сыграно","Матч саны"),"0",true)
                        input("wins",t("Побед","Жеңістер"),"0",true)
                    }
                    txt(t("Подробности профиля","Профиль туралы мәлімет"),19,fg,true)
                    txt(t("Необязательные поля. Указывайте только публичные данные.","Міндетті емес. Тек жариялауға болатын деректерді жазыңыз."),13,muted)
                    input("schedule",t("Дни и время, по Астане","Күндері мен уақыты, Астана уақытымен"))
                    input("format",if(kind=="team")t("Формат и лига","Формат пен лига") else t("Формат и длительность занятия","Сабақ форматы мен ұзақтығы"))
                    input("focus",if(kind=="team")t("Кого ищете, роль и условия","Қажетті рөл мен талаптар") else t("Специализация","Мамандану бағыты"))
                    input("level",t("Для какого уровня","Ойыншының қажетті деңгейі"))
                    input("pool",t("Карты через запятую","Карталар, үтір арқылы"))
                    input("lineup",if(kind=="team")t("Состав: ник — роль, через ;","Құрам: лақап ат — рөл, ; арқылы") else t("Этапы занятия через ;","Сабақ кезеңдері, ; арқылы"))
                    input("goalText",if(kind=="team")t("Цели на сезон","Маусымдағы мақсат") else t("Что получит ученик","Сабақ нәтижесі"))
                    input("awards",t("Достижения, через ; (необязательно)","Жетістіктер, ; арқылы (міндетті емес)"))
                }
            }
            action(if(kind in listOf("coach","team"))t("Сохранить черновик","Жобаны сақтау") else t("Сохранить","Сақтау"),true){save()}
            if(key>0)action(t("Удалить","Жою")){confirm{db.delete(key);finish()}}
        }
    }
    fun save(){
        if(busy)return toast(t("Подождите…","Күте тұрыңыз…"))
        val o=JSONObject(artwork.toString())
        fun invalid(k:String){fields[k]?.apply{error=t("Проверьте значение","Мәнді тексеріңіз");requestFocus()}}
        for((k,e) in fields){
            val v=e.text.toString().trim()
            if(v.isBlank() && k !in setOf("server","awards","schedule","format","focus","level","pool","lineup","goalText") && !(k=="note" && kind=="match") && !(kind=="plan" && k!="name" && k.last()!='1'))return invalid(k)
            if((e.inputType and android.text.InputType.TYPE_MASK_CLASS)==android.text.InputType.TYPE_CLASS_NUMBER && v.isNotBlank()){
                val range=when(k){"years"->0..60;"students","lessons","matches","wins"->0..1000000;"goal"->1..600;"lvl"->1..10;"gap"->1..15;"slots"->1..5;"price"->0..1000000;else->if(kind=="plan")1..120 else 0..999}
                if(v.toIntOrNull() !in range)return invalid(k)
            }
            o.put(k,v)
        }
        if(kind=="network"){
            val u=o.getString("server").trimEnd('/')
            if(u.isNotEmpty() && !Regex("""https://[A-Za-z0-9._:-]+|http://(10\.0\.2\.2|127\.0\.0\.1):[0-9]+""").matches(u))return invalid("server")
            o.put("server",u)
            if(u!=str("server")||o.getString("faceNick")!=str("faceNick")){set("cache","");set("remote","")}
        }
        if(kind=="match"){
            if(runCatching{LocalDate.parse(o.getString("date"))<=LocalDate.now()}.getOrDefault(false).not())return invalid("date")
            if(o.getInt("hs")>o.getInt("k"))return invalid("hs")
            if(o.getInt("us")+o.getInt("them")==0)return invalid("us")
        }
        if(kind=="note")o.put("map",str("currentMap"))
        if(kind=="plan")for(j in 1..5)if(o.optString("s$j").isEmpty()!=o.optString("m$j").isEmpty())return invalid(if(o.optString("s$j").isEmpty())"s$j" else "m$j")
        if(kind=="team" && o.optInt("wins")>o.optInt("matches"))return invalid("wins")
        if(o.has("contact")&&!Regex("@?[a-zA-Z0-9_]{5,32}").matches(o.getString("contact")))return invalid("contact")
        if(kind=="profile"||kind=="network"){
            val changes=prefs.edit()
            fields.keys.forEach{changes.putString(it,o.getString(it))}
            if(kind=="profile")changes.putString("playerArt",artwork.toString())
            changes.apply()
        }
        else {
            val id=db.save(kind,o,key)
            if(kind=="plan")set("plan",id)
            if(kind=="team"||kind=="coach")toast(t("Черновик в разделе «Мои заявки»","Жоба «Өтінімдерім» бөлімінде"))
        }
        finish()
    }
}
