package kz.fraglab

import android.content.res.ColorStateList
import android.graphics.*
import android.os.Bundle
import android.view.*
import android.widget.*
import androidx.fragment.app.Fragment
import androidx.appcompat.app.AlertDialog
import com.google.android.material.bottomnavigation.BottomNavigationView

class Main:Base(){
    lateinit var nav:BottomNavigationView
    val labels get()=listOf(t("Главная","Басты"),t("Карты","Карталар"),t("Тренировки","Жаттығу"),t("Статистика","Статистика"),t("Профиль","Профиль"))
    override fun onCreate(state:Bundle?){
        super.onCreate(state)
        setContentView(R.layout.main)
        insets(findViewById(R.id.root))
        findViewById<TextView>(R.id.brand).apply{
            setTextColor(accent)
            compoundDrawableTintList=ColorStateList.valueOf(accent)
            setOnClickListener{go(0)}
        }
        val bar=findViewById<LinearLayout>(R.id.languages)
        bar.tag=flag("kk")
        listOf("RU","ҚАЗ",nick.take(1).uppercase()).forEachIndexed{j,s->
            bar.addView(TextView(this).apply{
                text=s;gravity=Gravity.CENTER;setTypeface(null,Typeface.BOLD)
                val active=(j==1)==flag("kk") && j<2
                background=shape(if(j==2)purple else if(active)tile else bg,dp(if(j==2)20 else 10))
                setTextColor(if(j==2)ink else if(active)accent else muted)
                setOnClickListener{if(j==2)go(4) else if(!active){set("kk",j==1);recreate()}}
            },dp(42),dp(40))
        }
        nav=findViewById(R.id.nav)
        nav.setBackgroundColor(tile)
        nav.itemActiveIndicatorColor=ColorStateList.valueOf(if(light)color("DEF4BD") else color("313F25"))
        val tint=ColorStateList(arrayOf(intArrayOf(android.R.attr.state_checked),intArrayOf()),intArrayOf(accent,muted))
        nav.itemIconTintList=tint;nav.itemTextColor=tint
        val icons=listOf(R.drawable.tab0,R.drawable.tab1,R.drawable.tab2,R.drawable.tab3,R.drawable.tab4)
        labels.forEachIndexed{j,name->nav.menu.add(0,100+j,j,name).setIcon(icons[j])}
        nav.setOnItemSelectedListener{show(it.itemId-100);true}
        if(state==null){
            show(0)
            if(!device.contains("active"))authenticate()
            else when(intent.getIntExtra("directory",-1)){
                0->people(false)
                1->people(true)
            }
        }
    }
    fun go(n:Int){nav.selectedItemId=100+n}
    fun show(n:Int){
        val fm=supportFragmentManager
        if(fm.isStateSaved)return
        fm.popBackStackImmediate(null,androidx.fragment.app.FragmentManager.POP_BACK_STACK_INCLUSIVE)
        val screen=when(n){0->Home();1->Atlas();2->Training();3->Stats();else->Profile()}
        fm.beginTransaction().replace(R.id.content,screen).commit()
    }
    fun push(f:Fragment){
        supportFragmentManager.beginTransaction().replace(R.id.content,f).addToBackStack(null).commit()
    }
    fun directory(b:LinearLayout){
        with(b){
            txt(t("Тренеры и команды Казахстана","Қазақстан жаттықтырушылары мен командалары"),16,fg,true)
            row().apply{
                action(t("Найти тренера","Жаттықтырушы іздеу"),true){people(false)}
                action(t("Найти команду","Команда іздеу"),true){people(true)}
            }
        }
    }
    fun people(team:Boolean){push(Community().apply{arguments=Bundle().apply{putBoolean("team",team)}})}
    override fun onResume(){
        super.onResume()
        val bar=findViewById<LinearLayout>(R.id.languages)
        bar.removeViewAt(2)
        bar.addView(playerAvatar(playerArt().optString("photo"),40,str("avatar",nick.take(1).uppercase())).apply{
            setOnClickListener{go(4)}
        },dp(40),dp(40))
        if(bar.tag!=null && bar.tag!=flag("kk"))recreate()

    }

}
abstract class Page:Fragment(){
    val a get()=requireActivity() as Main
    lateinit var box:LinearLayout
    override fun onCreateView(inflater:LayoutInflater,container:ViewGroup?,state:Bundle?):View{
        box=a.column()
        return a.scroll(box).apply{id=R.id.scroll}
    }
    override fun onResume(){
        super.onResume()
        if(this !is Training && a.deadline()!=0L){
            val plan=a.program()
            a.prepare(plan)
            a.finishWorkout(plan)
        }
        refresh()
    }
    fun refresh(){if(view!=null){box.removeAllViews();a.draw(box)}}
    abstract fun Main.draw(b:LinearLayout)
    fun Main.back(b:LinearLayout){b.action(t("‹  Назад","‹  Артқа")){supportFragmentManager.popBackStack()}}
}
