package kz.fraglab

import android.content.*
import android.graphics.*
import android.os.Bundle
import android.text.InputType
import android.util.Base64
import android.widget.*
import androidx.appcompat.app.AlertDialog
import java.net.*
import java.security.*
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec
import org.json.JSONObject

class Accounts(context:Context){
    private val registry=context.getSharedPreferences("accounts",0)
    private fun digest(chars:CharArray,salt:ByteArray):ByteArray{
        val spec=PBEKeySpec(chars,salt,600000,256)
        return try{SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded}
        finally{spec.clearPassword()}
    }
    fun local(email:String,password:CharArray,create:Boolean):String?{
        val key="local:"+email.trim().lowercase()
        try{
            synchronized(Accounts::class.java){
                val saved=registry.getString(key,null)
                if(create){
                    if(saved!=null)return null
                    val salt=ByteArray(16).also{SecureRandom().nextBytes(it)}
                    val id=java.util.UUID.randomUUID().toString()
                    val record=id+":"+encode(salt)+":"+encode(digest(password,salt))
                    check(registry.edit().putString(key,record).commit())
                    return id
                }
                val parts=saved?.split(":")?:return null
                val actual=digest(password,decode(parts[1]))
                return parts[0].takeIf{MessageDigest.isEqual(actual,decode(parts[2]))}
            }
        }finally{password.fill('\u0000')}
    }
    companion object{
        fun encode(bytes:ByteArray)=Base64.encodeToString(bytes,Base64.NO_WRAP or Base64.URL_SAFE or Base64.NO_PADDING)
        fun decode(text:String)=Base64.decode(text,Base64.NO_WRAP or Base64.URL_SAFE)
    }
}

class Auth:Base(){
    private var create=false
    private var busy=false
    private val host get()=getString(R.string.faceit_gateway).trimEnd('/')
    override fun onCreate(state:Bundle?){
        super.onCreate(state)
        create=state?.getBoolean("create")?:false
        draw()
    }
    override fun onSaveInstanceState(out:Bundle){
        out.putBoolean("create",create)
        super.onSaveInstanceState(out)
    }
    private fun enter(id:String,identity:String="",name:String="",target:Int=-1){
        if(isFinishing||isDestroyed)return
        if(id.isNotEmpty()){
            val p=getSharedPreferences("player"+id,0)
            val edit=p.edit().putString("identity",identity)
            if(!p.contains("nick"))edit.putString("nick",name)
            if(id.startsWith("face-"))edit.putString("server",host).putString("faceNick",name)
            edit.apply()
        }
        device.edit().putString("active",id).apply()
        startActivity(Intent(this,Main::class.java).putExtra("directory",target)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK))
        finish()
    }
    private fun draw(){
        val b=column()
        val content=scroll(b);setContentView(content);insets(content)
        with(b){
            row().apply{
                txt("FRAGLAB",24,accent,true,2.5f).setTypeface(null,Typeface.BOLD_ITALIC)
                listOf("RU","ҚАЗ").forEachIndexed{j,s->action(s,(j==1)==flag("kk")){if(!busy){set("kk",j==1);draw()}}}
            }
            scene(this,0,116){
                txt("FRAGLAB   /   CS2",12,lime,true).letterSpacing=.08f
                txt(if(create)t("Регистрация","Тіркелу") else t("Добро пожаловать","Қош келдіңіз"),20,android.graphics.Color.WHITE,true).apply{
                    layoutParams=LinearLayout.LayoutParams(dp(162),W)
                }
            }
            txt(t("Локальный аккаунт на этом устройстве. Почта служит логином.","Осы құрылғыдағы жергілікті аккаунт. Пошта логин ретінде қолданылады."),13,muted)
            segments(this,listOf(t("Вход","Кіру"),t("Регистрация","Тіркелу")),if(create)1 else 0){if(!busy){create=it==1;draw()}}
            val name=if(create)field(t("Игровой ник","Ойын аты")).apply{id=701} else null
            val mail=field("Email").apply{id=702;inputType=InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS}
            fun secret(label:String)=field(label).apply{
                inputType=InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
                isSaveEnabled=false
            }
            val pass=secret(t("Пароль","Құпиясөз")+if(create)t(" · от 8 символов"," · кемінде 8 таңба") else "")
            val repeatPass=if(create)secret(t("Повторите пароль","Құпиясөзді қайталаңыз")) else null
            val send=action(if(create)t("Создать аккаунт","Аккаунт ашу") else t("Войти","Кіру"),true){}
            send.setOnClickListener{
                if(busy)return@setOnClickListener
                val email=mail.text.toString().trim().lowercase()
                val user=name?.text?.toString()?.trim().orEmpty()
                val password=pass.text.toString()
                when{
                    name!=null && user.length !in 2..24->name.error=t("От 2 до 24 символов","2–24 таңба")
                    !android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()->mail.error=t("Проверьте email","Поштаны тексеріңіз")
                    password.length<8->pass.error=t("Минимум 8 символов","Кемінде 8 таңба")
                    repeatPass!=null&&password!=repeatPass.text.toString()->repeatPass.error=t("Пароли не совпадают","Құпиясөздер сәйкес емес")
                    else->{
                        val registration=create
                        val chars=password.toCharArray()
                        busy=true;send.isEnabled=false;send.text=t("Проверка…","Тексеру…")
                        Thread{
                            val result=runCatching{Accounts(applicationContext).local(email,chars,registration)}
                            runOnUiThread{
                                if(isDestroyed||isFinishing)return@runOnUiThread
                                busy=false;send.isEnabled=true
                                send.text=if(create)t("Создать аккаунт","Аккаунт ашу") else t("Войти","Кіру")
                                val id=result.getOrNull()
                                when{
                                    result.isFailure->toast(t("Ошибка хранилища","Сақтау қатесі"))
                                    id!=null->enter(id,email,user)
                                    create->mail.error=t("Этот email уже зарегистрирован","Бұл пошта тіркелген")
                                    else->pass.error=t("Неверный email или пароль","Пошта немесе құпиясөз қате")
                                }
                            }
                        }.start()
                    }
                }
            }
            action(t("Войти через FACEIT","FACEIT арқылы кіру")){if(!busy)connect()}.apply{
                backgroundTintList=android.content.res.ColorStateList.valueOf(orange);setTextColor(ink)
            }
            if(host.isEmpty())txt(t("FACEIT Connect пока не подключён","FACEIT Connect әлі қосылмаған"),13,muted)
            action(t("Продолжить как гость","Қонақ ретінде жалғастыру")){if(!busy)enter("")}
            txt(t("Поиск без регистрации · Казахстан","Тіркелусіз іздеу · Қазақстан"),15,fg,true)
            row().apply{
                action(t("Найти тренера","Жаттықтырушы іздеу")){if(!busy)enter("",target=0)}
                action(t("Найти команду","Команда іздеу")){if(!busy)enter("",target=1)}
            }
        }
    }
    private fun connect(){
        if(!host.startsWith("https://")){
            AlertDialog.Builder(this).setTitle("FACEIT Connect")
                .setMessage(t("Для входа разработчику нужно подключить OAuth-клиент FACEIT. Пока можно создать локальный аккаунт.","Кіру үшін әзірлеуші FACEIT OAuth клиентін қосуы керек. Әзірше жергілікті аккаунт ашуға болады."))
                .setPositiveButton("OK",null).show()
            return
        }
        val proof=Accounts.encode(ByteArray(32).also{SecureRandom().nextBytes(it)})
        val challenge=Accounts.encode(MessageDigest.getInstance("SHA-256").digest(proof.toByteArray()))
        val code=EditText(this).apply{isSingleLine=true;hint=t("Одноразовый код","Бір реттік код")}
        AlertDialog.Builder(this).setTitle("FACEIT Connect").setView(code)
            .setMessage(t("После входа вернитесь сюда и вставьте код из браузера.","Кіргеннен кейін осында оралып, браузердегі кодты енгізіңіз."))
            .setNegativeButton(t("Отмена","Бас тарту"),null).setPositiveButton("OK"){_,_->
                val ticket=code.text.toString().trim()
                busy=true
                Thread{
                    val data=runCatching{
                        val c=URL("$host/oauth/redeem").openConnection() as HttpURLConnection
                        try{
                            c.instanceFollowRedirects=false;c.readTimeout=12000;c.connectTimeout=8000;c.doOutput=true
                            c.setRequestProperty("Content-Type","application/json")
                            c.outputStream.use{it.write(JSONObject().put("ticket",ticket).put("proof",proof).toString().toByteArray())}
                            val o=JSONObject(c.inputStream.bufferedReader().use{it.readText()})
                            val sub=o.getString("sub");require(sub.isNotBlank())
                            Accounts.encode(MessageDigest.getInstance("SHA-256").digest(sub.toByteArray())) to o.getString("name")
                        }finally{c.disconnect()}
                    }
                    runOnUiThread{
                        busy=false
                        data.onSuccess{(id,n)->enter("face-$id","FACEIT · $n",n)}
                            .onFailure{toast(t("Код недействителен. Войдите заново.","Код жарамсыз. Қайта кіріңіз."))}
                    }
                }.start()
            }.show()
        open("$host/oauth/start?challenge=$challenge")
    }
}
