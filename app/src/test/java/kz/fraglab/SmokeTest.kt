package kz.fraglab
import org.junit.*
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.json.JSONObject
import android.content.Intent
import android.widget.EditText
import android.widget.Button
import androidx.core.view.children

@RunWith(RobolectricTestRunner::class)
@Config(sdk=[34])
class SmokeTest {
    @Test fun galleryAndSettings(){
        val controller=Robolectric.buildActivity(Main::class.java)
        val a=controller.get()
        a.device.edit().putString("active","").commit()
        controller.setup()
        a.push(SettingsPage())
        a.supportFragmentManager.executePendingTransactions()
        val art=JSONObject()
        for(key in artKeys){
            val id=a.importArt(android.net.Uri.parse("android.resource://kz.fraglab/"+R.raw.league),key)
            Assert.assertEquals(64,id.length)
            art.put(key,id)
        }
        val personal=JSONObject().put("photo",art.getString("photo")).put("banner",art.getString("banner"))
        a.set("playerArt",personal)
        a.go(4)
        a.supportFragmentManager.executePendingTransactions()
        val profile=a.supportFragmentManager.findFragmentById(R.id.content) as Profile
        for(i in 0..2){profile.requireArguments().putInt("section",i);profile.refresh()}
        val edit=Robolectric.buildActivity(Editor::class.java,Intent().putExtra("kind","profile")).setup()
        edit.get().save()
        Assert.assertEquals(personal.toString(),a.playerArt().toString())
        edit.pause().stop().destroy()
        a.attachArt(art)
        for(key in artKeys)Assert.assertTrue(art.getString(key).length>64)
        controller.pause().stop().destroy()
    }
    @Test fun countdownAndCalendar(){
        val c=Robolectric.buildActivity(Main::class.java)
        val a=c.get()
        a.device.edit().putString("active","").commit()
        c.setup()
        val plan=a.program()
        Assert.assertEquals(15,plan.duration)
        Assert.assertEquals(0,plan.stage(900))
        Assert.assertEquals(1,plan.stage(600))
        Assert.assertEquals(2,plan.stage(300))
        a.startWorkout(plan)
        val end=a.deadline()
        Assert.assertTrue(end>0)
        a.set("kk",true)
        a.prepare(a.program())
        Assert.assertEquals(end,a.deadline())
        Assert.assertEquals(20,a.seconds(plan,end-19700))
        Assert.assertFalse(a.finishWorkout(plan,end-1))
        Assert.assertTrue(a.finishWorkout(plan,end))
        Assert.assertFalse(a.finishWorkout(plan,end+1))
        Assert.assertEquals(1,a.history().size)
        Assert.assertEquals(15,a.history()[0].num("mins"))
        Assert.assertEquals(900,a.seconds(plan))
        c.pause().stop().destroy()
    }
    @Test fun reactionRound(){
        val c=Robolectric.buildActivity(Main::class.java)
        val a=c.get()
        a.device.edit().putString("active","").commit()
        c.setup()
        val game=Reaction()
        a.push(game)
        a.supportFragmentManager.executePendingTransactions()
        val start=game.box.children.filterIsInstance<Button>().first()
        val board=game.box.children.filterIsInstance<Panel>().single()
        start.performClick()
        board.performClick()
        repeat(5){
            org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idleFor(1500,java.util.concurrent.TimeUnit.MILLISECONDS)
            val target=board.getChildAt(1)
            Assert.assertEquals(android.view.View.VISIBLE,target.visibility)
            target.performClick()
        }
        Assert.assertEquals(83,a.db.all("reaction").single().num("accuracy"))
        c.pause().stop().destroy()
    }
    @Test fun authentication(){
        val c=Robolectric.buildActivity(Auth::class.java).setup()
        val auth=Accounts(c.get())
        val id=auth.local("player@example.org","example-pass".toCharArray(),true)
        Assert.assertNotNull(id)
        Assert.assertNull(auth.local("PLAYER@example.org","other-pass".toCharArray(),true))
        Assert.assertNull(auth.local("player@example.org","wrong-pass".toCharArray(),false))
        Assert.assertEquals(id,auth.local("PLAYER@example.org","example-pass".toCharArray(),false))
        c.pause().stop().destroy()
    }
    @Test @Config(qualifiers="sw720dp-w960dp-h720dp") fun tablet(){
        val controller=Robolectric.buildActivity(Main::class.java)
        val a=controller.get()
        a.device.edit().putString("active","").commit()
        a.set("light",true)
        a.set("kk",true)
        controller.setup()
        a.go(1)
        a.supportFragmentManager.executePendingTransactions()
        val atlas=a.supportFragmentManager.findFragmentById(R.id.content) as Atlas
        atlas.select("Inferno")
        val child=atlas.childFragmentManager
        child.executePendingTransactions()
        Assert.assertTrue(child.findFragmentById(R.id.listPane) is MapList)
        Assert.assertTrue(child.findFragmentById(R.id.detailPane) is MapInfo)
        controller.recreate()
        controller.pause().stop().destroy()
    }
    @Test fun screens(){
        val controller=Robolectric.buildActivity(Main::class.java)
        val a=controller.get()
        a.device.edit().putString("active","").commit()
        controller.setup()
        val fm=a.supportFragmentManager
        fun checkPage(type:Class<*>){
            fm.executePendingTransactions()
            Assert.assertEquals(type,fm.findFragmentById(R.id.content)!!.javaClass)
        }
        checkPage(Home::class.java)
        a.people(false);checkPage(Community::class.java)
        a.people(true);checkPage(Community::class.java)
        for(team in listOf(true,false))for(tab in 0..2){
            a.push(Details().apply{arguments=android.os.Bundle().apply{
                putString("data",a.demoProfile(team,tab).data.toString())
                putBoolean("demo",true)
                putInt("tab",tab)
            }})
            checkPage(Details::class.java)
        }
        a.push(Applications());checkPage(Applications::class.java)
        a.push(Staff());checkPage(Staff::class.java)
        a.details(Entry(0,JSONObject().put("kind","team").put("matches",20).put("wins",13).put("awards","League;Cup")));checkPage(Details::class.java)
        a.go(1);checkPage(Atlas::class.java)
        (fm.findFragmentById(R.id.content) as Atlas).select("Mirage");checkPage(MapInfo::class.java)
        a.go(2);checkPage(Training::class.java)
        a.push(Reaction());checkPage(Reaction::class.java)
        a.go(3);checkPage(Stats::class.java)
        a.go(4);checkPage(Profile::class.java)
        a.set("kk",true);a.go(0);checkPage(Home::class.java)
        Assert.assertEquals("Басты",a.labels.first())
        val id=a.db.save("test",JSONObject().put("name","a"))
        a.db.save("test",JSONObject().put("name","b"),id)
        Assert.assertEquals("b",a.db.all("test").first()["name"])
        a.db.delete(id)
        Assert.assertTrue(a.db.all("test").isEmpty())
        controller.pause().stop().destroy()
    }
    @Test fun forms(){
        for(kind in listOf("match","coach","team","note","profile","cross","network","plan")){
            val c=Robolectric.buildActivity(Editor::class.java,Intent().putExtra("kind",kind)).setup()
            val a=c.get()
            if(kind=="match"){
                a.fields.getValue("us").setText("13")
                a.fields.getValue("them").setText("9")
                a.save()
                Assert.assertEquals(1,a.db.all(kind).first().result())
            }
            c.pause().stop().destroy()
        }
    }
}
