package rc

import org.json.JSONObject

data class AuthProfile(val name:String,val mobile:String,val town:String){
 companion object{
  fun validate(name:String,mobile:String,town:String):AuthProfile{
   val n=name.trim();val t=town.trim()
   val digits=mobile.trim().replace(Regex("[ -]"),"").removePrefix("+91")
   require(n.length in 2..100){"Enter your full name (2–100 characters)."}
   require(t.length in 2..100){"Enter your village, town or city."}
   require(Regex("[6-9][0-9]{9}").matches(digits)){"Enter a valid 10-digit Indian mobile number."}
   return AuthProfile(n,"+91"+digits,t)
  }
 }
 fun payload(email:String,created:Long?):JSONObject{
  val timestamp=JSONObject().put(".sv","timestamp")
  return JSONObject().put("name",name).put("mobile",mobile).put("town",town).put("email",email)
   .put("createdAt",created?:timestamp).put("updatedAt",timestamp)
 }
}


/** Values from the authenticated Firebase user and their own profile record only. */
data class AccountSummary(val email:String,val emailVerified:Boolean,val name:String,val mobile:String,val town:String){
 companion object{
  fun from(email:String,verified:Boolean,profile:JSONObject?):AccountSummary{
   val owned=profile?.takeIf{it.optString("email").equals(email,ignoreCase=true)}
   return AccountSummary(email,verified,owned?.optString("name").orEmpty(),owned?.optString("mobile").orEmpty(),owned?.optString("town").orEmpty())
  }
 }
}
