package kz.fraglab
import android.os.Bundle
import android.view.*
import android.widget.*
import androidx.fragment.app.Fragment

class Atlas:Fragment(){
    val wide get()=resources.configuration.screenWidthDp>=600
    override fun onCreateView(inflater:LayoutInflater,container:ViewGroup?,state:Bundle?):View{
        return LinearLayout(requireContext()).apply{
            addView(FrameLayout(context).apply{id=R.id.listPane},LinearLayout.LayoutParams(0,F,1f))
            addView(FrameLayout(context).apply{id=R.id.detailPane;visibility=if(wide)View.VISIBLE else View.GONE},LinearLayout.LayoutParams(0,F,1.3f))
        }
    }
    override fun onViewCreated(v:View,s:Bundle?){
        val fm=childFragmentManager
        val tx=fm.beginTransaction()
        if(fm.findFragmentById(R.id.listPane)==null)tx.add(R.id.listPane,MapList())
        val old=fm.findFragmentById(R.id.detailPane)
        if(wide && old==null)tx.add(R.id.detailPane,MapInfo())
        if(!wide && old!=null)tx.remove(old)
        tx.commit()
    }
    fun select(name:String){
        val host=activity as Main
        host.set("currentMap",name);host.set("seen$name",true)
        if(wide)childFragmentManager.beginTransaction().replace(R.id.detailPane,MapInfo()).commit()
        else host.push(MapInfo())
    }
}
class MapList:Page(){
    override fun Main.draw(b:LinearLayout){with(b){
        title(t("Карты CS2","CS2 карталары"))
        val fav=flag("onlyStars")
        segments(this,listOf(t("Все","Барлығы"),t("Избранное","Таңдаулы")),if(fav)1 else 0){set("onlyStars",it==1);refresh()}
        val library=db.all("note").groupBy{it["map"]}
        maps.forEachIndexed{j,m->
            if(!fav||flag("star$m")){
                val panel=scene(this,j+1,115){
                    txt("CS2    /    0"+(j+1),11,lime,true).letterSpacing=.08f
                    txt(m,24,android.graphics.Color.WHITE,true)
                    val n=library[m].orEmpty().size
                    txt(if(n>0)t("Заметки","Жазбалар")+"   "+n else zones[j].joinToString("  ·  "),12,android.graphics.Color.WHITE).setShadowLayer(7f,1f,2f,android.graphics.Color.BLACK)
                }
                panel.setOnClickListener{(parentFragment as Atlas).select(m)}
                panel.addView(pill(if(flag("star$m"))"★" else "☆",0xb9111119.toInt(),lime,22).apply{
                    setPadding(0,0,0,0)
                    contentDescription=m+" · "+t("Избранное","Таңдаулы")
                    setOnClickListener{
                        set("star$m",!flag("star$m"));refresh()
                        (parentFragment?.childFragmentManager?.findFragmentById(R.id.detailPane) as? MapInfo)?.refresh()
                    }
                },FrameLayout.LayoutParams(dp(44),dp(44),android.view.Gravity.END).apply{topMargin=dp(10);marginEnd=dp(10)})
            }
        }
        if(fav&&maps.none{flag("star$it")})txt(t("Нет избранных карт","Таңдаулы карталар жоқ"))
    }}
}
val zones=listOf(listOf("Mid","Palace","Connector","Market"),listOf("Banana","Apartments","Library","Pit"),listOf("Long","Short","Tunnels","Mid"),listOf("Cave","Donut","Temple","Mid"),listOf("Ramp","Heaven","Lobby","Outside"))
class MapInfo:Page(){
    override fun Main.draw(b:LinearLayout){with(b){
        if(parentFragment==null)back(this)
        val m=str("currentMap",maps.first())
        scene(this,maps.indexOf(m)+1,128){
            txt("CS2    /    "+t("КАРТА","КАРТА"),11,lime,true)
            txt(m,28,android.graphics.Color.WHITE,true)
        }
        action(if(flag("star$m"))t("★  В избранном","★  Таңдаулыда") else t("☆  В избранное","☆  Таңдаулыға қосу")){
            set("star$m",!flag("star$m"));refresh()
            (parentFragment?.childFragmentManager?.findFragmentById(R.id.listPane) as? MapList)?.refresh()
        }
        val names=listOf(t("Центр, дворец, соединитель, рынок","Орта, сарай, өткел, базар"),t("Банан, квартиры, библиотека, яма","Банан, пәтерлер, кітапхана, шұңқыр"),t("Длинная, короткая, туннели, центр","Ұзын жол, қысқа жол, туннельдер, орта"),t("Пещера, пончик, храм, центр","Үңгір, сақина, ғибадатхана, орта"),t("Рампа, верх, холл, улица","Пандус, жоғарғы қабат, дәліз, сырт"))
        val idx=maps.indexOf(m)
        txt(t("Игровые позиции","Ойын орындары"),17,fg,true)
        zones[idx].zip(names[idx].split(", ")).forEach{(en,local)->card{txt(en,17,accent,true);txt(local,14,muted)}}
        action(t("Обзор карты ↗","Картаға шолу ↗")){open("https://liquipedia.net/counterstrike/"+m.replace(" ","_"))}
        txt(t("Раскидки CS2","CS2 лақтыру нүктелері"),18,fg,true)
        val tags=listOf("Smoke","Flash","Molotov")
        val filter=str("category")
        action((filter.ifEmpty{t("Все категории","Барлық санаттар")})+"  ▾"){
            choose("CS2",listOf(t("Все","Барлығы"))+tags){set("category",if(it==0)"" else tags[it-1]);refresh()}
        }
        val spots=listOf(listOf("Window","A Site","B Site"),listOf("CT","Banana","Pit"),listOf("Xbox","Long","B Site"),listOf("Mid","A Site","Cave"),listOf("Outside","Ramp","A Site"))
        tags.forEachIndexed{j,tag->
            if(filter.isEmpty()||filter==tag){
                val spot=spots[idx][j]
                val key="clip$m$tag"
                card{
                    txt("$tag   ·   $spot",16,fg,true)
                    row().apply{
                        action("YouTube  ↗"){
                            open("https://www.youtube.com/results?search_query="+android.net.Uri.encode("CS2 $m $spot $tag lineup"))
                        }
                        action(if(flag(key))"★" else "☆"){set(key,!flag(key));refresh()}
                    }
                }
            }
        }
        action(t("+ Заметка","+ Жазба"),true){set("currentMap",m);edit("note")}
        db.all("note").filter{it["map"]==m}.forEach{e->card(tile,{edit("note",e.id)}){txt(e["note"])}}
    }}
}
