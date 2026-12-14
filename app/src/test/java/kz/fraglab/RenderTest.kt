package kz.fraglab

import android.graphics.*
import android.view.View
import java.io.File
import org.junit.*
import org.junit.runner.RunWith
import org.robolectric.*
import org.robolectric.annotation.*

@RunWith(RobolectricTestRunner::class)
@Config(sdk=[34],qualifiers="w393dp-h852dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class RenderTest {
    @Test fun preview(){
        val c=Robolectric.buildActivity(Main::class.java)
        var a=c.get()
        a.device.edit().putString("active","").commit()
        c.setup()
        fun shot(s:String){
            a.supportFragmentManager.executePendingTransactions()
            Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
            val root=a.findViewById<View>(R.id.root)
            val w=a.dp(393); val h=a.dp(819)
            root.measure(View.MeasureSpec.makeMeasureSpec(w,View.MeasureSpec.EXACTLY),View.MeasureSpec.makeMeasureSpec(h,View.MeasureSpec.EXACTLY))
            root.layout(0,0,w,h)
            val b=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888)
            root.draw(Canvas(b))
            Assert.assertTrue(root.width>0 && root.height>0)
            Assert.assertTrue(a.supportFragmentManager.findFragmentById(R.id.content)!!.isVisible)
            System.getenv("FRAG_PREVIEW")?.let{dir->File(dir,s+"16.png").outputStream().use{b.compress(Bitmap.CompressFormat.PNG,100,it)}}
            b.recycle()
        }
        for(n in 0..4){a.go(n);shot("page"+n)}
        a.go(0)
        a.supportFragmentManager.executePendingTransactions()
        val main=a.supportFragmentManager.findFragmentById(R.id.content) as Home
        val banner=(0 until main.box.childCount).map{main.box.getChildAt(it)}.filterIsInstance<Scene>().single()
        banner.performClick()
        shot("active")
        Assert.assertTrue(a.deadline()>0)
        a.push(Reaction())
        shot("reflex")
        a.go(0)
        a.supportFragmentManager.executePendingTransactions()
        a.set("kk",true);a.set("light",true)
        c.recreate()
        a=c.get()
        a.go(0);shot("kz")
        Assert.assertEquals("Басты",a.labels[0])
        Assert.assertTrue(a.light)
        Assert.assertTrue(a.deadline()>0)
        c.pause().stop().destroy()
    }
}
