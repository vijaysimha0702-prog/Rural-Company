package rc
import android.content.*
import android.os.*
import android.net.Uri
import org.json.JSONObject

class Store:ContentProvider(){
 override fun onCreate()=true
 @Synchronized override fun call(method:String,arg:String?,extras:Bundle?):Bundle {
  val ctx=context!!
  val partner=Binder.getCallingUid()!=Process.myUid()
  if(partner && (callingPackage!="${ctx.packageName.substringBeforeLast('.')}.partner" ||
    ctx.packageManager.checkSignatures(Binder.getCallingUid(),Process.myUid())!=0)) throw SecurityException()
  val prefs=ctx.getSharedPreferences("demo",0)
  val current=prefs.getString("state",null)?.let{JSONObject(it)}?:Demo.initial()
  val result=Demo.apply(current,method,JSONObject(arg?:"{}"),partner)
  if(method!="state")check(prefs.edit().putString("state",result.toString()).commit())
  return Bundle().apply{putString("data",Demo.visibleState(result,partner).toString())}
 }
 override fun getType(u:Uri):String?=null
 override fun insert(u:Uri,v:ContentValues?):Uri?=null
 override fun query(u:Uri,p:Array<out String>?,s:String?,a:Array<out String>?,o:String?):android.database.Cursor?=null
 override fun delete(u:Uri,s:String?,a:Array<out String>?)=0
 override fun update(u:Uri,v:ContentValues?,s:String?,a:Array<out String>?)=0
}

