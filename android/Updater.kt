package rc

import android.app.*
import android.content.*
import android.content.pm.PackageManager
import android.net.Uri
import android.os.*
import android.provider.Settings
import android.database.Cursor
import android.database.MatrixCursor
import android.provider.OpenableColumns
import java.io.File
import java.net.URL
import java.net.HttpURLConnection
import java.security.MessageDigest

class Updater(private val a:Main){
 private var working=false
 private var pendingInstall=false
 private val file get()=File(a.cacheDir,"verified-update.apk")
 private val appRole get()=if(a.partner)"partner" else "app"
 private val installed get()=a.packageManager.getPackageInfo(a.packageName,0)
 @Suppress("DEPRECATION")
 private fun code(p:android.content.pm.PackageInfo)=if(Build.VERSION.SDK_INT>=28)p.longVersionCode else p.versionCode.toLong()
 fun versionName()=installed.versionName?:"Unknown"
 private fun dialog(title:String,message:String){
  if(!a.isFinishing&&!a.isDestroyed)AlertDialog.Builder(a).setTitle(title).setMessage(message).setPositiveButton("OK",null).show()
 }
 fun check(){
  if(working)return
  val id=a.resources.getIdentifier("release_database_url","string",a.packageName)
  val base=if(id==0)"" else a.getString(id).trimEnd('/')
  if(base.isBlank()||!a.packageName.startsWith("com.ruralcompany.mobile.")){
   AlertDialog.Builder(a).setTitle("Check for updates").setMessage("Installed: "+versionName()+"\nThis preview does not use the permanent update channel. Install the first signed release when available; future updates will preserve that app's data.")
    .setPositiveButton("OK",null).setNeutralButton("Release page"){_,_->a.startActivity(Intent(Intent.ACTION_VIEW,Uri.parse("https://github.com/vijaysimha0702-prog/Rural-Company/releases")))}.show()
   return
  }
  working=true
  val progress=ProgressDialog.show(a,"Software update","Checking Firebase for the latest release…",true,false)
  Thread{
   val result=runCatching{
    val url=URL("$base/releases/latest/$appRole.json")
    require(url.protocol=="https" && (url.host.endsWith(".firebaseio.com")||url.host.endsWith(".firebasedatabase.app")))
    val c=url.openConnection() as HttpURLConnection
    try{
     c.connectTimeout=10000;c.readTimeout=10000;c.instanceFollowRedirects=false
     check(c.responseCode==200){"Update service unavailable (HTTP "+c.responseCode+")"}
     val raw=c.inputStream.bufferedReader().use{it.readText()}
     check(raw.length<=32768)
     if(raw.trim()=="null")null else ReleaseInfo.parse(raw,a.packageName,appRole)
    }finally{c.disconnect()}
   }
   a.runOnUiThread{
    working=false
    if(a.isFinishing||a.isDestroyed)return@runOnUiThread
    progress.dismiss()
    result.fold({release->
     if(release==null||release.versionCode<=code(installed))dialog("You're up to date","Installed version: "+versionName())
     else AlertDialog.Builder(a).setTitle("Update available").setMessage("Installed: "+versionName()+"\nAvailable: "+release.versionName+"\n\n"+release.notes)
      .setNegativeButton("Later",null).setPositiveButton("Download update"){_,_->download(release)}.show()
    },{dialog("Update check failed","Check your connection and try again. "+(it.message?:""))})
   }
  }.start()
 }
 @Suppress("DEPRECATION")
 private fun signatures(p:android.content.pm.PackageInfo):Set<String>{
  val sigs=if(Build.VERSION.SDK_INT>=28)p.signingInfo?.apkContentsSigners else p.signatures
  return sigs.orEmpty().map{it.toCharsString()}.toSet()
 }
 @Suppress("DEPRECATION")
 private fun verify(release:ReleaseInfo){
  val flags=if(Build.VERSION.SDK_INT>=28)PackageManager.GET_SIGNING_CERTIFICATES else PackageManager.GET_SIGNATURES
  val candidate=a.packageManager.getPackageArchiveInfo(file.absolutePath,flags)?:error("Invalid APK")
  val current=a.packageManager.getPackageInfo(a.packageName,flags)
  check(candidate.packageName==a.packageName&&code(candidate)==release.versionCode&&code(candidate)>code(current)){"APK package or version mismatch"}
  val signer=signatures(candidate)
  check(signer.isNotEmpty()&&signer==signatures(current)){"APK signature does not match this installation"}
 }
 private fun download(release:ReleaseInfo){
  if(working)return
  working=true;pendingInstall=false;file.delete()
  val progress=ProgressDialog(a).apply{setTitle("Downloading update");setProgressStyle(ProgressDialog.STYLE_HORIZONTAL);max=100;setCancelable(false);show()}
  Thread{
   val result=runCatching{
    val c=URL(release.url).openConnection() as HttpURLConnection
    try{
     c.connectTimeout=15000;c.readTimeout=30000;c.instanceFollowRedirects=true
     check(c.responseCode==200&&c.url.protocol=="https"){"Download failed"}
     val md=MessageDigest.getInstance("SHA-256")
     var total=0L;var last=-1
     c.inputStream.use{input->file.outputStream().use{output->
      val buffer=ByteArray(32768)
      while(true){
       val n=input.read(buffer);if(n<0)break
       total+=n;check(total<=release.bytes){"Unexpected download size"}
       md.update(buffer,0,n);output.write(buffer,0,n)
       val pct=(100*total/release.bytes).toInt()
       if(pct!=last){last=pct;a.runOnUiThread{progress.progress=pct}}
      }
     }}
     check(total==release.bytes){"Incomplete APK"}
     check(md.digest().joinToString(""){"%02x".format(it.toInt() and 255)}==release.sha256){"APK checksum mismatch"}
     verify(release)
    }finally{c.disconnect()}
   }
   a.runOnUiThread{
    working=false
    if(a.isFinishing||a.isDestroyed)return@runOnUiThread
    progress.dismiss()
    result.fold({AlertDialog.Builder(a).setTitle("Ready to install").setMessage("The signed APK has been verified. Android will ask you to confirm the update. Your existing data stays in place.").setNegativeButton("Later",null).setPositiveButton("Install update"){_,_->install()}.show()},
    {file.delete();dialog("Update download failed",it.message?:"Invalid download")})
   }
  }.start()
 }
 private fun install(){
  if(!file.isFile)return
  if(!a.packageManager.canRequestPackageInstalls()){
   pendingInstall=true
   AlertDialog.Builder(a).setTitle("Allow installation").setMessage("Android requires permission to install updates from Rural Company. Enable it in Settings and return to the app.").setNegativeButton("Cancel"){_,_->pendingInstall=false}
    .setPositiveButton("Open Settings"){_,_->try{a.startActivity(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,Uri.parse("package:"+a.packageName)))}catch(e:Exception){pendingInstall=false;dialog("Installation unavailable","Open your Android installation settings.")}}.show()
   return
  }
  pendingInstall=false
  val uri=Uri.parse("content://"+a.packageName+".updates/verified-update.apk")
  try{a.startActivity(Intent(Intent.ACTION_VIEW).setDataAndType(uri,"application/vnd.android.package-archive").addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION))}
  catch(e:Exception){dialog("Installation unavailable","Android could not open the package installer.")}
 }
 fun onResume(){if(pendingInstall&&a.packageManager.canRequestPackageInstalls()){pendingInstall=false;install()}}
}

class UpdateFileProvider:ContentProvider(){
 override fun onCreate()=true
 private fun file(u:Uri):File{
  require(u.path=="/verified-update.apk")
  return File(context!!.cacheDir,"verified-update.apk")
 }
 override fun openFile(u:Uri,mode:String):ParcelFileDescriptor{
  require(mode=="r");return ParcelFileDescriptor.open(file(u),ParcelFileDescriptor.MODE_READ_ONLY)
 }
 override fun getType(u:Uri)="application/vnd.android.package-archive"
 override fun query(u:Uri,p:Array<out String>?,s:String?,args:Array<out String>?,o:String?):Cursor{
  val f=file(u);val cols=p?.toList()?:listOf(OpenableColumns.DISPLAY_NAME,OpenableColumns.SIZE)
  return MatrixCursor(cols.toTypedArray()).apply{addRow(cols.map{when(it){OpenableColumns.DISPLAY_NAME->f.name;OpenableColumns.SIZE->f.length();else->null}}.toTypedArray())}
 }
 override fun insert(u:Uri,v:ContentValues?):Uri?=null
 override fun delete(u:Uri,s:String?,a:Array<out String>?)=0
 override fun update(u:Uri,v:ContentValues?,s:String?,a:Array<out String>?)=0
}
