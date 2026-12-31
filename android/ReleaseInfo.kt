package rc

import org.json.JSONObject
import java.net.URI

data class ReleaseInfo(val packageName:String,val versionCode:Long,val versionName:String,val url:String,val sha256:String,val bytes:Long,val notes:String){
 companion object{
  fun parse(raw:String,expectedPackage:String,role:String):ReleaseInfo{
   val j=JSONObject(raw)
   require(j.getString("packageName")==expectedPackage){"Release belongs to a different app"}
   val code=j.getLong("versionCode")
   require(code in 1..2100000000)
   val name=j.getString("versionName")
   require(name.length in 1..80)
   val url=j.getString("downloadUrl")
   val uri=URI(url)
   val file=if(role=="partner")"RuralPartner.apk" else "RuralCompany.apk"
   require(uri.scheme=="https"&&uri.host=="github.com"&&uri.port==-1&&uri.rawUserInfo==null&&uri.rawQuery==null&&uri.rawFragment==null&&
    uri.path=="/vijaysimha0702-prog/Rural-Company/releases/download/stable-$code/$file"){"Unexpected release download source"}
   val hash=j.getString("sha256").lowercase()
   require(hash.matches(Regex("[0-9a-f]{64}")))
   val size=j.getLong("bytes")
   require(size in 1..100_000_000)
   return ReleaseInfo(expectedPackage,code,name,url,hash,size,j.optString("notes").take(1000))
  }
 }
}
