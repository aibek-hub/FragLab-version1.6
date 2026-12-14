package kz.fraglab

import android.os.Bundle
import android.widget.*
import android.text.InputType
import androidx.appcompat.app.AlertDialog
import java.net.*
import java.security.SecureRandom
import org.json.*

fun Main.communityHost()=str("server").ifBlank{
    if(android.os.Build.MODEL.contains("sdk",true)||android.os.Build.HARDWARE.startsWith("ranchu"))"http://10.0.2.2:8080" else ""
}
private fun Main.ownerSecret(host:String):String{
    val key="requests:$host"
    return str(key).ifBlank{Accounts.encode(ByteArray(32).also{SecureRandom().nextBytes(it)}).also{set(key,it)}}
}
private class ApiFailure(val status:Int):Exception()
fun Page.communityCall(path:String,body:JSONObject?=null,staff:String?=null,done:(JSONObject)->Unit){
    val app=a
    val host=app.communityHost()
    if(host.isBlank()){app.edit("network");return}
    val credential=staff?:if(path=="/list")null else app.ownerSecret(host)
    app.toast(app.t("Соединение…","Қосылу…"))
    Thread{
        val result=runCatching{
            val media=path=="/submit" && body!=null && artKeys.any{body.has(it)}
            if(media)app.attachArt(body!!)
            val c=URL(host+(if(media)"/submit/images" else path)).openConnection() as HttpURLConnection
            try{
                c.connectTimeout=4500;c.readTimeout=8000;c.instanceFollowRedirects=false
                if(credential!=null)c.setRequestProperty("Authorization","Bearer $credential")
                if(body!=null){
                    c.doOutput=true;c.setRequestProperty("Content-Type","application/json")
                    c.outputStream.use{it.write(body.toString().toByteArray())}
                }
                if(c.responseCode!=200)throw ApiFailure(c.responseCode)
                JSONObject(c.inputStream.bufferedReader().use{it.readText()})
            }finally{c.disconnect()}
        }
        app.runOnUiThread{
            if(isAdded && view!=null && app.communityHost()==host && !app.isFinishing){
                runCatching{done(result.getOrThrow());refresh()}.onFailure{err->
                    app.toast(when((err as? ApiFailure)?.status){
                        403->app.t("Доступ запрещён. Проверьте ключ сотрудника.","Рұқсат жоқ. Қызметкер кілтін тексеріңіз.")
                        404->app.t("Обновите и перезапустите сервер FragLab","FragLab серверін жаңартып, қайта қосыңыз")
                        409->app.t("Статус изменился. Обновите список.","Күй өзгерді. Тізімді жаңартыңыз.")
                        400->app.t("Проверьте поля анкеты и описание","Сауалнама мен сипаттаманы тексеріңіз")
                        else->app.t("Сервер недоступен. Запустите сервер FragLab на ПК.","Сервер қолжетімсіз. Компьютерде FragLab серверін іске қосыңыз.")
                    })
                }
            }
        }
    }.start()
}
fun Main.applications(kind:String=""){
    if(account.isBlank()){
        AlertDialog.Builder(this).setMessage(t("Для подачи заявки войдите в аккаунт.","Өтінім беру үшін аккаунтқа кіріңіз."))
            .setPositiveButton(t("Войти","Кіру")){_,_->authenticate()}.setNegativeButton(t("Отмена","Бас тарту"),null).show()
        return
    }
    push(Applications())
    if(kind.isNotEmpty())edit(kind)
}
fun Main.details(e:Entry){
    push(Details().apply{arguments=Bundle().apply{
        putString("data",e.data.toString());putBoolean("demo",e.id==0L||e.data.optBoolean("demo"))
    }})
}
private fun Main.info(b:LinearLayout,e:Entry){
    val team=e["kind"]=="team"||(!e.data.has("kind")&&e.data.has("slots")&&!e.data.has("price"))
    with(b){
        txt(if(team)t("КОМАНДА","КОМАНДА") else t("ТРЕНЕР","ЖАТТЫҚТЫРУШЫ"),12,accent,true)
        title(e["name"])
        txt(e["city"]+"   ·   "+e["lang"]+"   ·   FACEIT "+e["lvl"],14,muted)
        txt(if(team)t("Свободных мест","Бос орын")+"   "+e["slots"] else e["price"]+t(" ₸ за час"," ₸ / сағ"),17,accent,true)
        txt(e["note"].ifBlank{t("Описание не указано","Сипаттама жоқ")})
        txt(t("Статистика","Статистика"),17,fg,true)
        fun stat(label:String,value:String){
            row().apply{txt(label,14,muted,false,2f);txt(value.ifBlank{"—"},16,fg,true).gravity=android.view.Gravity.END}
        }
        stat(if(team)t("Команде, лет","Команданың жасы") else t("Стаж, лет","Өтілі, жыл"),e["years"])
        if(team){
            stat(t("Матчи","Матчтар"),e["matches"]);stat(t("Победы","Жеңістер"),e["wins"])
            stat(t("Процент побед","Жеңіс үлесі"),if(e.num("matches")>0)"%.1f%%".format(100.0*e.num("wins")/e.num("matches")) else "—")
        }else{
            stat(t("Учеников","Оқушылар"),e["students"]);stat(t("Проведено занятий","Өткізілген сабақтар"),e["lessons"])
        }
        txt(t("Достижения","Жетістіктер"),17,fg,true)
        val awards=e["awards"].split(';').map{it.trim()}.filter{it.isNotEmpty()}
        if(awards.isEmpty())txt(t("Не указаны","Көрсетілмеген"),14,muted)
        awards.forEach{txt("★   $it",15,accent)}
        profileFields(team).forEach{(key,label)->if(e[key].isNotBlank()){txt(label,13,muted);txt(e[key])}}
        if(e["contact"].isNotBlank())txt("Telegram   @"+e["contact"].removePrefix("@"),14,muted)
    }
}
private fun JSONArray.entries()=List(length()){Entry(0,getJSONObject(it))}
class Applications:Page(){
    override fun Main.draw(b:LinearLayout){with(b){
        back(this)
        title(t("Мои заявки","Өтінімдерім"))
        action(t("Стать тренером","Жаттықтырушы болу"),true){edit("coach")}
        action(t("Зарегистрировать команду","Команданы тіркеу"),true){edit("team")}
        val host=communityHost()
        val cache="myRequests:$host"
        txt(t("В каталог попадают только одобренные заявки.","Каталогқа тек мақұлданған өтінімдер шығады."),14,muted)
        action(t("Обновить статусы","Күйді жаңарту")){communityCall("/mine"){set(cache,it.getJSONArray("items"))}}
        action(t("Настройки сервера","Сервер баптаулары")){edit("network")}
        val drafts=listOf("coach","team").flatMap{kind->db.all(kind).map{kind to it}}
        val history=JSONArray(str(cache,"[]")).entries()
        if(drafts.isEmpty()&&history.isEmpty())txt(t("Заявок пока нет","Әзірше өтінім жоқ"),15,muted)
        drafts.forEach{(kind,e)->
            card{
                gallery(this,e)
                txt(t("ЧЕРНОВИК","ЖОБА"),12,muted,true)
                txt(e["name"]+" · "+e["city"],17,fg,true)
                action(t("Изменить","Өзгерту")){edit(kind,e.id)}
                action(t("Отправить на проверку","Тексеруге жіберу"),true){
                    if(host.isBlank())edit("network")
                    else AlertDialog.Builder(this@draw).setTitle(e["name"])
                        .setMessage(t("Отправить анкету на проверку? После одобрения изображения, описание, статистика, достижения и Telegram станут публичными.","Тексеруге жібересіз бе? Мақұлданған соң суреттер, сипаттама, статистика, жетістіктер мен Telegram жарияланады.")+"\n\n"+host)
                        .setNegativeButton(t("Отмена","Бас тарту"),null).setPositiveButton(t("Отправить","Жіберу")){_,_->
                            communityCall("/submit",JSONObject(e.data.toString()).put("kind",kind)){
                                set(cache,it.getJSONArray("items"))
                                if(db.all(kind).any{d->d.id==e.id&&d.data.toString()==e.data.toString()})db.delete(e.id)
                                toast(t("Заявка передана сотрудникам","Өтінім қызметкерлерге жіберілді"))
                            }
                        }.show()
                }
            }
        }
        history.forEach{item->
            val e=Entry(0,item.data.getJSONObject("body"))
            card{
                gallery(this,e)
                val state=item["status"]
                txt("#"+item["id"]+" · "+when(state){"approved"->t("Одобрена","Мақұлданды");"rejected"->t("Отклонена","Қабылданбады");else->t("На проверке","Тексерілуде")},15,if(state=="approved")accent else muted,true)
                txt(e["name"]+" · "+e["city"],17,fg,true)
                if(item["reason"].isNotEmpty())txt(item["reason"])
                if(state=="rejected")action(t("Исправить и подать заново","Түзетіп қайта беру")){
                    val kind=e["kind"]
                    edit(kind,db.save(kind,e.data))
                }
            }
        }
    }}
}
class Staff:Page(){
    private var token=""
    private var archive=JSONArray()
    private var status=0
    private var type=0
    private var opened=-1
    private var query=""
    private var generation=0
    private var queue=JSONArray()
    private fun clearPanel(){
        generation++;token="";queue=JSONArray();archive=JSONArray()
        opened=-1;status=0;type=0;query=""
    }
    private fun update(response:JSONObject){
        queue=response.getJSONArray("items")
        archive=response.optJSONArray("archive")?:JSONArray()
        opened=-1
    }
    override fun onStop(){super.onStop();clearPanel();box.removeAllViews()}
    private fun load(key:String){
        val request=++generation
        communityCall("/staff/queue",staff=key){if(isResumed && request==generation){update(it);token=key}}
    }
    private fun decide(e:Entry,ok:Boolean){
        val host=a
        val dialog=AlertDialog.Builder(host).setTitle(if(ok)host.t("Опубликовать анкету?","Сауалнама жариялансын ба?") else host.t("Почему заявка отклонена?","Өтінім неге қабылданбады?"))
        val note=EditText(host).apply{hint=host.t("Причина для автора","Авторға себеп");filters=arrayOf(android.text.InputFilter.LengthFilter(220))}
        if(!ok)dialog.setView(note) else dialog.setMessage(e.data.getJSONObject("body").getString("name"))
        dialog.setNegativeButton(host.t("Отмена","Бас тарту"),null).setPositiveButton("OK"){_,_->
            val reason=note.text.toString().trim()
            if(!ok&&reason.isEmpty())host.toast(note.hint.toString())
            else if(token.isNotBlank())communityCall("/staff/decision",JSONObject().put("id",e.num("id")).put("decision",if(ok)"approved" else "rejected").put("reason",reason),token){
                if(!isResumed||token.isEmpty())return@communityCall
                generation++;update(it)
                host.set("remote",it.getJSONArray("public"))
                host.toast(host.t("Решение сохранено","Шешім сақталды"))
            }
        }.show()
    }
    override fun Main.draw(b:LinearLayout){with(b){
        bar(this,t("Модерация","Модерация"),if(token.isEmpty())t("Сервер","Сервер") else t("Выйти","Шығу")){
            if(token.isBlank())edit("network") else {clearPanel();refresh()}
        }
        val server=communityHost()
        txt(server.ifBlank{t("Укажите сервер в профиле","Профильде серверді көрсетіңіз")},14,muted)
        if(token.isEmpty()){
            card{
            txt("FRAGLAB   /   STAFF",12,accent,true).letterSpacing=.12f
            title(t("Панель сотрудников","Қызметкерлер панелі"))
            val key=field(t("Ключ сотрудника","Қызметкер кілті")).apply{
                inputType=InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
                isSaveEnabled=false
            }
            action(t("Войти в панель","Панельге кіру"),true){
                val value=key.text.toString().trim()
                if(value.isBlank())key.error=key.hint?:t("Введите ключ","Кілтті енгізіңіз") else load(value)
            }
            txt(t("Ключ выдаёт владелец сервера. После выхода из раздела потребуется повторный вход.","Кілтті сервер иесі береді. Бөлімнен шыққан соң қайта кіру қажет."),14,muted)
            }
        }else{
            val all=queue.entries()+archive.entries()
            val groups=listOf("pending","approved","rejected").map{code->all.filter{it["status"]==code}}
            tabs(this,listOf(t("В очереди","Кезекте"),t("Одобрено","Мақұлданды"),t("Отказано","Бас тарту")).mapIndexed{i,v->v+" · "+groups[i].size},status,accent){status=it;opened=-1;refresh()}
            val kinds=listOf(t("Все","Барлығы"),t("Команды","Командалар"),t("Тренеры","Бапкерлер"))
            row().apply{
                action(kinds[type]+"  ▾"){choose(t("Тип заявки","Өтінім түрі"),kinds){type=it;refresh()}}
                action(t("Обновить","Жаңарту")){load(token)}
            }
            val search=field(t("Имя, город или номер","Аты, қала немесе нөмір"),query)
            val stack=column();add(stack)
            fun showRows(){with(stack){
                removeAllViews()
                val found=groups[status].filter{item->
                    val e=Entry(-1,item.data.getJSONObject("body"))
                    (type==0||(type==1)==e.isTeam) && listOf(e["name"],e["city"],item["id"]).any{it.contains(query.trim(),true)}
                }
                if(found.isEmpty())card{txt(t("Заявок не найдено","Өтінім табылмады"),16,muted)}
                found.forEach{item->
                    val e=Entry(-1,item.data.getJSONObject("body"))
                    val id=item.num("id")
                    val expanded=opened==id
                    card{
                        txt("#"+id+"   /   "+item["created"]+"   ·   "+if(e.isTeam)t("Команда","Команда") else t("Тренер","Бапкер"),12,tone(e.isTeam),true)
                        if(!expanded)txt(e["name"]+"  ·  "+e["city"],18,fg,true)
                        if(expanded){
                            gallery(this,e,token)
                            info(this,e)
                            if(item["reviewed"].isNotBlank())txt(item["reviewed"],13,muted)
                            if(item["reason"].isNotBlank())txt(item["reason"],15,if(light)fg else orange,true)
                            if(status==0)row().apply{
                                action(t("Одобрить","Мақұлдау"),true){decide(item,true)}
                                action(t("Отклонить","Қабылдамау")){decide(item,false)}
                            }
                        }
                        action(if(expanded)t("Свернуть  −","Жинау  −") else t("Открыть заявку  +","Өтінімді ашу  +")){opened=if(expanded)-1 else id;showRows()}
                    }
                }
            }}
            showRows()
            search.addTextChangedListener(object:android.text.TextWatcher{
                override fun afterTextChanged(s:android.text.Editable?){query=s.toString();showRows()}
                override fun beforeTextChanged(s:CharSequence?,start:Int,count:Int,after:Int){}
                override fun onTextChanged(s:CharSequence?,start:Int,before:Int,count:Int){}
            })
        }
    }}
}
