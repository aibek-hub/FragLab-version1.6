package kz.fraglab

import android.widget.*
import android.view.*
import android.text.TextWatcher
import android.text.Editable
import org.json.JSONArray

class Community:Page(){
    val team get()=requireArguments().getBoolean("team")
    var city="";var lang="";var level=0;var maxPrice=0;var query=""
    var expanded=false

    override fun Main.draw(b:LinearLayout){with(b){
        val teamNow=team
        val tint=tone(teamNow)
        val kind=if(teamNow)"team" else "coach"
        bar(b,t("Казахстан","Қазақстан")+"  /  CS2",t("Мои заявки","Өтінімдерім")){applications()}
        tabs(this,listOf(t("Тренеры","Жаттықтырушылар"),t("Команды","Командалар")),if(teamNow)1 else 0,tint){
            if((it==1)!=teamNow){
                requireArguments().putBoolean("team",it==1)
                query="";refresh()
            }
        }
        val all=t("Все города","Барлық қалалар")
        val langs=listOf(t("Язык","Тіл"),"RU","ҚАЗ")
        val count=listOf(city!="",lang!="",level!=0,!teamNow&&maxPrice>0).count{it}
        val header=row()
        val search=EditText(context).apply{
            hint=t("Поиск по имени","Аты бойынша іздеу");setText(query)
            setTextColor(fg);setHintTextColor(muted);textSize=15f
            isSingleLine=true;background=shape(tile,dp(14));pad(12)
            imeOptions=android.view.inputmethod.EditorInfo.IME_ACTION_DONE
        }
        header.add(search,0,dp(48),1.6f)
        header.action(t("Фильтры","Сүзгілер")+(if(count>0)" $count" else if(expanded)" −" else " +"),expanded){expanded=!expanded;refresh()}
        if(expanded){
            row().apply{
                action(city.ifEmpty{all}+" ▾"){choose(all,listOf(all)+cities){city=if(it==0)"" else cities[it-1];refresh()}}
                action(lang.ifEmpty{langs[0]}+" ▾"){choose(langs[0],langs){lang=if(it==0)"" else langs[it];refresh()}}
            }
            row().apply{
                action(if(level==0)"FACEIT ▾" else "LVL $level+"){choose("FACEIT",listOf("—")+(1..10).map{"$it+"}){level=it;refresh()}}
                if(!teamNow)action(if(maxPrice==0)t("Цена ▾","Баға ▾") else "≤ $maxPrice ₸"){
                    val prices=listOf(0,3000,5000,8000,10000,15000,25000)
                    choose("₸",prices.map{if(it==0)"—" else "≤ $it ₸"}){maxPrice=prices[it];refresh()}
                }
                action(t("Сброс","Тазарту")){city="";lang="";level=0;maxPrice=0;query="";refresh()}
            }
        }
        val banner=row()
        val n=banner.txt("",13,muted)
        banner.txt("↻  "+t("Обновить","Жаңарту"),14,tint,true).apply{
            gravity=Gravity.END or Gravity.CENTER_VERTICAL;minHeight=dp(40)
            setOnClickListener{communityCall("/list"){set("remote",it.getJSONArray("items"))}}
        }
        val results=column();add(results,0)
        val remote=JSONArray(str("remote").ifBlank{"[]"})
        val net=List(remote.length()){Entry(-1,remote.getJSONObject(it))}.filter{it["kind"]==kind}
        val records=net+if(flag("hideExamples"))emptyList() else List(3){demoProfile(teamNow,it)}
        fun showResults(){
            results.removeAllViews()
            val data=records.filter{e->
                (city==""||e["city"]==city)&&e["lang"].contains(lang)&&e.num("lvl")>=level&&(teamNow||maxPrice==0||e.num("price")<=maxPrice)&&
                listOf("name","city","pool","focus","lineup").any{e[it].contains(query,true)}
            }
            n.text=t("Найдено","Табылды")+"  ·  "+data.size
            if(data.isEmpty())results.txt(t("Попробуйте изменить фильтры","Сүзгілерді өзгертіп көріңіз"))
            data.forEach{e->
                results.card(tile,{details(e)}){
                    val r=LinearLayout(context).apply{gravity=Gravity.CENTER_VERTICAL}
                    add(r,0)
                    val size=dp(if(resources.configuration.screenWidthDp<365)64 else 84)
                    r.addView(cover(e,false),size,size)
                    val info=column();r.add(info,12)
                    info.txt(e["name"],19,fg,true)
                    info.txt(e["city"]+"  ·  "+e["lang"],13,muted)
                    info.txt("LVL "+e["lvl"]+"  /  "+offer(e),14,tint,true)
                    val open=TextView(context).apply{text="›";setTextColor(muted);textSize=25f;gravity=Gravity.END}
                    r.addView(open,dp(17),W)
                    val summary=e["focus"].ifBlank{e["note"]}
                    val foot=row()
                    foot.txt(summary,14,fg).apply{maxLines=2;ellipsize=android.text.TextUtils.TruncateAt.END}
                    if(e.id==0L){
                        val label=TextView(context).apply{
                            text=t("ДЕМО","ҮЛГІ");textSize=11f;setTextColor(muted);background=shape(bg,dp(7))
                            setPadding(dp(7),dp(3),dp(7),dp(3))
                        }
                        foot.addView(label)
                    }
                }
            }
        }
        showResults()
        search.addTextChangedListener(object:TextWatcher{
            override fun afterTextChanged(s:Editable?){query=s.toString().trim();showResults()}
            override fun beforeTextChanged(s:CharSequence?,start:Int,count:Int,after:Int){}
            override fun onTextChanged(s:CharSequence?,start:Int,before:Int,count:Int){}
        })
        action(if(teamNow)t("Зарегистрировать команду","Команданы тіркеу") else t("Стать тренером","Жаттықтырушы болу"),true){applications(kind)}
    }}
}
