package kz.fraglab

import android.graphics.*
import android.media.ExifInterface
import android.net.Uri
import android.widget.*
import android.util.Base64
import java.io.*
import java.net.*
import java.security.MessageDigest
import java.util.concurrent.Executors
import org.json.JSONObject

val artKeys=listOf("photo","logo","banner")
private val workers=Executors.newFixedThreadPool(3)
private fun ByteArray.digest()=MessageDigest.getInstance("SHA-256").digest(this).joinToString(""){"%02x".format(it)}
private fun Base.asset(id:String):File{
    require(id.matches(Regex("[a-f0-9]{64}")))
    return File(filesDir,"art-$account-$id.jpg")
}
fun Base.importArt(uri:Uri,key:String):String{
    fun stream()=requireNotNull(contentResolver.openInputStream(uri))
    val opt=BitmapFactory.Options().apply{inJustDecodeBounds=true}
    stream().use{BitmapFactory.decodeStream(it,null,opt)}
    require(opt.outWidth in 1..32000 && opt.outHeight in 1..32000)
    opt.inSampleSize=1
    while(maxOf(opt.outWidth,opt.outHeight)/opt.inSampleSize>2048)opt.inSampleSize*=2
    opt.inJustDecodeBounds=false
    val rotation=runCatching{stream().use{ExifInterface(it).getAttributeInt(ExifInterface.TAG_ORIENTATION,1)}}.getOrDefault(1)
    val source=requireNotNull(stream().use{BitmapFactory.decodeStream(it,null,opt)})
    val wide=key=="banner"
    val w=if(wide)900 else 320
    val h=if(wide)360 else 320
    val out=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888)
    val canvas=Canvas(out)
    canvas.drawColor(ink)
    canvas.translate(w/2f,h/2f)
    if(rotation in listOf(2,4,5,7))canvas.scale(-1f,1f)
    canvas.rotate(when(rotation){3,4->180f;5,6->90f;7,8->-90f;else->0f})
    val x=(if(rotation in 5..8)h else w).toFloat()/source.width
    val y=(if(rotation in 5..8)w else h).toFloat()/source.height
    val scale=if(key=="logo")minOf(x,y) else maxOf(x,y)
    canvas.scale(scale,scale)
    canvas.drawBitmap(source,-source.width/2f,-source.height/2f,Paint(Paint.FILTER_BITMAP_FLAG))
    source.recycle()
    val bytes=ByteArrayOutputStream()
    for(q in listOf(88,74,55,35)){
        bytes.reset();check(out.compress(Bitmap.CompressFormat.JPEG,q,bytes))
        if(bytes.size()<=200000)break
    }
    out.recycle()
    require(bytes.size()<=200000)
    val data=bytes.toByteArray()
    return data.digest().also{asset(it).writeBytes(data)}
}
fun Base.attachArt(body:JSONObject){
    artKeys.forEach{key->
        val id=body.optString(key)
        if(id.isNotBlank())body.put(key,Base64.encodeToString(asset(id).readBytes(),Base64.NO_WRAP))
    }
}
fun Base.artImage(id:String,staff:String?=null,small:Boolean=false,localOnly:Boolean=false):ImageView{
    val view=ImageView(this).apply{
        background=shape(bg,dp(13));clipToOutline=true;scaleType=ImageView.ScaleType.CENTER_CROP
    }
    val host=(this as? Main)?.communityHost().orEmpty()
    workers.execute{
        val bitmap=runCatching{
            val file=asset(id).let{if(it.exists()||staff!=null)it else File(cacheDir,"art-$id")}
            val bytes=if(file.exists())file.readBytes() else {
                require(!localOnly)
                val c=URL("$host/media/$id").openConnection() as HttpURLConnection
                try{
                    c.instanceFollowRedirects=false;c.connectTimeout=4000;c.readTimeout=6000
                    if(staff!=null)c.setRequestProperty("Authorization","Bearer $staff")
                    require(c.responseCode==200 && c.contentLength in 1..200000)
                    ByteArray(c.contentLength).also{buf->DataInputStream(c.inputStream).use{it.readFully(buf)}
                        require(buf.digest()==id)
                        if(staff==null)File(cacheDir,"art-$id").writeBytes(buf)
                    }
                }finally{c.disconnect()}
            }
            val opt=BitmapFactory.Options().apply{inJustDecodeBounds=true}
            BitmapFactory.decodeByteArray(bytes,0,bytes.size,opt)
            require(opt.outWidth in 1..900 && opt.outHeight in 1..360)
            opt.inJustDecodeBounds=false;opt.inSampleSize=if(small)2 else 1
            requireNotNull(BitmapFactory.decodeByteArray(bytes,0,bytes.size,opt))
        }.getOrNull()
        view.post{if(!isDestroyed){
            if(bitmap!=null)view.setImageBitmap(bitmap)
            else view.setImageResource(android.R.drawable.ic_dialog_alert)
        }}
    }
    return view
}
fun Base.artLabel(key:String)=when(key){"photo"->t("Фото","Фото");"logo"->t("Логотип","Логотип");else->t("Баннер","Баннер")}
fun Base.gallery(b:LinearLayout,e:Entry,staff:String?=null){
    val keys=artKeys.filter{e[it].isNotEmpty()}
    if(keys.isEmpty())return
    with(b){
        if("banner" in keys)add(artImage(e["banner"],staff).apply{scaleType=ImageView.ScaleType.FIT_CENTER;adjustViewBounds=true})
        if(keys.any{it!="banner"})row().apply{
            keys.filter{it!="banner"}.forEach{key->
                val col=column();add(col)
                col.add(artImage(e[key],staff).apply{scaleType=ImageView.ScaleType.FIT_CENTER},0,dp(110))
                col.txt(artLabel(key),12,muted).gravity=17
            }
        }
    }
}
