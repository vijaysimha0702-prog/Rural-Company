package rc

import android.app.AlertDialog
import android.app.Dialog
import android.graphics.drawable.ColorDrawable
import android.view.Window
import android.view.WindowManager
import android.view.ViewGroup
import android.view.inputmethod.InputMethodManager
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.text.InputType
import android.util.Base64
import android.widget.*
import org.json.JSONObject
import java.net.URL
import java.net.URLEncoder
import java.net.HttpURLConnection
import java.security.KeyStore
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

// Public Firebase client identifier, not an administrative credential.
private const val AUTH_KEY="AIzaSyAmnQmdIJHBKg8SZExrye7P9xG060q6TVI"
private const val AUTH_DB="https://rural-company-78e5c-default-rtdb.asia-southeast1.firebasedatabase.app"
private class AuthFailure(val reason:String):Exception()
private class AuthVault(a:Main){
 private val prefs=a.getSharedPreferences("firebase-session",0)
 private val alias="rural-company-firebase-session"
 private fun key():SecretKey{
  val store=KeyStore.getInstance("AndroidKeyStore").apply{load(null)}
  (store.getKey(alias,null) as? SecretKey)?.let{return it}
  return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES,"AndroidKeyStore").apply{
   init(KeyGenParameterSpec.Builder(alias,KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
    .setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).build())
  }.generateKey()
 }
 fun save(token:String){
  val cipher=Cipher.getInstance("AES/GCM/NoPadding");cipher.init(Cipher.ENCRYPT_MODE,key())
  val encoded=Base64.encodeToString(cipher.iv+cipher.doFinal(token.toByteArray(Charsets.UTF_8)),Base64.NO_WRAP)
  check(prefs.edit().putString("refresh",encoded).commit())
 }
 fun read():String?=runCatching{
  val encoded=prefs.getString("refresh",null)?:return@runCatching null
  val bytes=Base64.decode(encoded,Base64.NO_WRAP)
  val cipher=Cipher.getInstance("AES/GCM/NoPadding")
  cipher.init(Cipher.DECRYPT_MODE,key(),GCMParameterSpec(128,bytes.copyOfRange(0,12)))
  String(cipher.doFinal(bytes.copyOfRange(12,bytes.size)),Charsets.UTF_8)
 }.getOrElse{clear();null}
 fun clear(){prefs.edit().remove("refresh").commit()}
}
class AccountAuth(private val a:Main){
 private val vault=AuthVault(a)
 private data class Session(val uid:String,val email:String,val id:String,val refresh:String,val verified:Boolean?=null)
 @Volatile private var session:Session?=null
 @Volatile private var profile:JSONObject?=null
 @Volatile private var emailVerified=false
 private var dialog:Dialog?=null
 private lateinit var panel:LinearLayout
 private var working=false
 private var accountLoadError=""
 private var lastVerifyRequestAt=0L
 fun cloudIdentity():CloudIdentity?=session?.let{CloudIdentity(it.uid,it.email,it.id)}
 fun summary():AccountSummary?=session?.let{AccountSummary.from(it.email,emailVerified,profile)}
 fun restoringAccount()=working
 fun refreshError()=accountLoadError
 private var mode="login"
 private var message=""
 private var emailDraft=""
 private fun encode(s:String)=URLEncoder.encode(s,"UTF-8")
 private fun request(url:String,method:String="POST",body:String?=null,contentType:String="application/json"):JSONObject{
  val c=URL(url).openConnection() as HttpURLConnection
  try{
   c.requestMethod=method;c.instanceFollowRedirects=false;c.connectTimeout=12000;c.readTimeout=15000
   if(url.startsWith("https://identitytoolkit.googleapis.com/")&&url.contains("accounts:sendOobCode"))c.setRequestProperty("X-Firebase-Locale","en")
   if(body!=null){c.doOutput=true;c.setRequestProperty("Content-Type",contentType);c.outputStream.use{it.write(body.toByteArray(Charsets.UTF_8))}}
   val status=c.responseCode
   val raw=(if(status in 200..299)c.inputStream else c.errorStream)?.bufferedReader()?.use{it.readText()}.orEmpty()
   if(status !in 200..299){
    val reason=runCatching{JSONObject(raw).getJSONObject("error").optString("message").substringBefore(" :")}.getOrDefault("")
    throw AuthFailure(reason.takeIf{it.matches(Regex("[A-Z_0-9]+"))}?: "REQUEST_FAILED")
   }
   return if(raw=="null"||raw.isBlank())JSONObject() else JSONObject(raw)
  }finally{c.disconnect()}
 }
 private fun call(action:String,body:JSONObject)=request("https://identitytoolkit.googleapis.com/v1/accounts:$action?key=$AUTH_KEY",body=body.toString())
 private fun fromCredentials(email:String,password:String,register:Boolean):Session{
  val result=call(if(register)"signUp" else "signInWithPassword",JSONObject().put("email",email).put("password",password).put("returnSecureToken",true))
  return Session(result.getString("localId"),result.getString("email"),result.getString("idToken"),result.getString("refreshToken"))
 }
 private fun renew(token:String):Session{
  val r=request("https://securetoken.googleapis.com/v1/token?key=$AUTH_KEY",body="grant_type=refresh_token&refresh_token="+encode(token),contentType="application/x-www-form-urlencoded")
  val id=r.getString("id_token");val user=lookup(id)
  return Session(r.getString("user_id"),user.getString("email"),id,r.getString("refresh_token"),user.optBoolean("emailVerified"))
 }
 private fun lookup(id:String)=call("lookup",JSONObject().put("idToken",id)).getJSONArray("users").getJSONObject(0)
 private fun store(s:Session){
  if(session?.uid!=s.uid){profile=null;emailVerified=false;lastVerifyRequestAt=0L}
  session=s;s.verified?.let{emailVerified=it};vault.save(s.refresh)
 }
 private fun db(s:Session,method:String="GET",body:JSONObject?=null)=request("$AUTH_DB/users/"+encode(s.uid)+".json?auth="+encode(s.id),method,body?.toString())
 private fun load(s:Session){
  emailVerified=s.verified?:lookup(s.id).optBoolean("emailVerified")
  profile=db(s).takeIf{it.has("name")}
 }
 private fun saveProfile(s:Session,p:AuthProfile){
  val old=db(s)
  val created=old.optLong("createdAt",-1).takeIf{it>=0}
  profile=db(s,"PUT",p.payload(s.email,created))
  // Fetch the authoritative stored profile rather than relying on the submitted values.
  profile=db(s).takeIf{it.has("name")}?:throw AuthFailure("PROFILE_NOT_FOUND")
 }
 private fun verify(s:Session):String{
  if(s.verified==true||emailVerified)return "Email is already verified."
  val time=android.os.SystemClock.elapsedRealtime()
  if(lastVerifyRequestAt>0&&time-lastVerifyRequestAt<60000)return "Please wait one minute before requesting another email. Check Spam and All Mail."
  val result=call("sendOobCode",JSONObject().put("requestType","VERIFY_EMAIL").put("idToken",s.id))
  if(!result.optString("email").equals(s.email,ignoreCase=true))throw AuthFailure("VERIFICATION_RESPONSE_INVALID")
  lastVerifyRequestAt=android.os.SystemClock.elapsedRealtime()
  return "Firebase accepted the verification request for your email address. Delivery may take a few minutes. Search your Inbox, Spam and All Mail for Rural Company. Open the link, then check verification status."
 }
 private fun reset(email:String){call("sendOobCode",JSONObject().put("requestType","PASSWORD_RESET").put("email",email))}
 private fun clear(){session=null;profile=null;emailVerified=false;lastVerifyRequestAt=0L;accountLoadError="";emailDraft="";vault.clear()}
 private fun errorText(e:Throwable):String=when((e as? AuthFailure)?.reason){
  "EMAIL_EXISTS"->"An account already exists. Sign in or reset your password."
  "INVALID_LOGIN_CREDENTIALS","INVALID_PASSWORD","EMAIL_NOT_FOUND","INVALID_EMAIL"->"Check your email and password."
  "WEAK_PASSWORD"->"Choose a stronger password."
  "TOO_MANY_ATTEMPTS_TRY_LATER","QUOTA_EXCEEDED"->"Too many attempts. Please try later."
  "USER_DISABLED","USER_NOT_FOUND","INVALID_REFRESH_TOKEN","TOKEN_EXPIRED","INVALID_ID_TOKEN"->"Your session has expired. Please sign in again."
  "OPERATION_NOT_ALLOWED"->"Email login is not available. Contact Rural Company support."
  "VERIFICATION_RESPONSE_INVALID"->"Firebase did not confirm the email request. Please retry later."
  "PROFILE_NOT_FOUND"->"Profile could not be fetched. Refresh account details."
  "UNAUTHORIZED_DOMAIN","INVALID_CONTINUE_URI"->"Firebase email verification configuration is invalid. Contact Rural Company support."
  "EMAIL_NOT_VERIFIED"->"Verify your email using the link in your inbox."
  else->"Could not connect or save your details. Please try again."
 }
 private fun refreshAccountScreen(){
  if(dialog?.isShowing!=true&&!a.isFinishing&&!a.isDestroyed&&(a.tab=="Account"||a.partner))a.render()
 }
 fun restore(force:Boolean=false){
  if(working||(!force&&dialog?.isShowing==true))return
  val token=session?.refresh?:vault.read()?:return
  runTask("Restoring your account…",accountRefresh=true){
   val fresh=renew(token);store(fresh);load(fresh);""
  }
 }
 private fun runTask(label:String,accountRefresh:Boolean=false,work:()->String){
  if(working)return
  working=true;message=label
  if(accountRefresh)accountLoadError=""
  if(dialog?.isShowing==true)draw() else refreshAccountScreen()
  Thread{
   var failed=false
   val result=try{work()}catch(e:Exception){
    failed=true
    if((e as? AuthFailure)?.reason in listOf("USER_DISABLED","USER_NOT_FOUND","INVALID_REFRESH_TOKEN","TOKEN_EXPIRED","INVALID_ID_TOKEN"))clear()
    (if(label=="Sending email…")"Verification request failed: " else "")+errorText(e)
   }
   a.runOnUiThread{
    working=false;message=result;a.accountSessionChanged()
    if(accountRefresh)accountLoadError=if(failed)result else ""
    else if(!failed)accountLoadError=""
    if(!a.isFinishing&&!a.isDestroyed){
     if(dialog?.isShowing==true)draw() else refreshAccountScreen()
    }
   }
  }.start()
 }
 fun open(){
  if(dialog?.isShowing==true)return
  mode="login";message=accountLoadError
  panel=LinearLayout(a).apply{orientation=1;isFocusableInTouchMode=true;setPadding(a.dp(22),a.dp(18),a.dp(22),a.dp(18))}
  val scroll=ScrollView(a).apply{addView(panel);isFillViewport=true}
  // A standard Dialog does not automatically set ALT_FOCUSABLE_IM when the
  // view is initially empty (AlertDialog does). Populate fields before show.
  val d=Dialog(a);dialog=d
  d.requestWindowFeature(Window.FEATURE_NO_TITLE)
  d.setContentView(scroll)
  d.setOnDismissListener{refreshAccountScreen()}
  draw()
  d.window?.apply{
   clearFlags(WindowManager.LayoutParams.FLAG_ALT_FOCUSABLE_IM or WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE)
   setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE or WindowManager.LayoutParams.SOFT_INPUT_STATE_UNSPECIFIED)
   setBackgroundDrawable(a.surface(Color.WHITE,20))
  }
  panel.requestFocus()
  d.show()
  d.window?.apply{
   setLayout(ViewGroup.LayoutParams.MATCH_PARENT,ViewGroup.LayoutParams.WRAP_CONTENT)
   clearFlags(WindowManager.LayoutParams.FLAG_ALT_FOCUSABLE_IM or WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE)
  }
  if(session==null&&!working)restore(force=true)
 }
 private fun text(s:String,size:Int=14,bold:Boolean=false):TextView=TextView(a).apply{
  text=s;textSize=size.toFloat();setTextColor(if(bold)a.ink else Color.rgb(83,103,113))
  typeface=android.graphics.Typeface.create(if(bold)"sans-serif-medium" else "sans-serif",0);setLineSpacing(a.dp(2).toFloat(),1f);setPadding(0,a.dp(6),0,a.dp(6));panel.addView(this)
 }
 private fun field(label:String,value:String="",type:Int=InputType.TYPE_CLASS_TEXT):EditText{
  text(label,13,true)
  return EditText(a).apply{
   hint=label;contentDescription=label;setText(value);isSingleLine=true;inputType=type;textSize=16f
   isFocusable=true;isFocusableInTouchMode=true;showSoftInputOnFocus=true
   setOnClickListener{
    requestFocus()
    // A tap must bring up the IME even if this field was already focused.
    post{if(isAttachedToWindow&&hasFocus())a.getSystemService(InputMethodManager::class.java).showSoftInput(this,InputMethodManager.SHOW_IMPLICIT)}
   }
   setTextColor(a.ink);setHintTextColor(a.secondary);setPadding(a.dp(12),0,a.dp(12),0)
   background=a.surface(Color.WHITE,12,a.line)
   panel.addView(this,LinearLayout.LayoutParams(-1,a.dp(50)))
  }
 }
 private fun button(label:String,primary:Boolean=true,action:()->Unit){
  val b=Button(a).apply{
   text=label;isAllCaps=false;textSize=15f;setTextColor(if(primary)Color.WHITE else a.green)
   typeface=android.graphics.Typeface.create("sans-serif-medium",0);stateListAnimator=null
   background=a.surface(if(primary)a.green else a.mint,12,if(primary)null else a.line)
   setOnClickListener{if(!working)action()}
  }
  panel.addView(b,LinearLayout.LayoutParams(-1,a.dp(49)).apply{topMargin=a.dp(10)})
 }
 private fun validEmail(email:String)=android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()
 private fun showError(s:String){a.notice(s)}
 private fun draw(){
  // Close the IME before replacing inputs, e.g. switching login/register.
  panel.findFocus()?.let{a.getSystemService(InputMethodManager::class.java).hideSoftInputFromWindow(it.windowToken,0)}
  panel.removeAllViews();panel.requestFocus();dialog?.setCancelable(!working);dialog?.setCanceledOnTouchOutside(!working)
  text(if(a.partner)"Rural Partner" else "Rural Company",15,true).apply{setTextColor(a.green);letterSpacing=0.08f}
  if(working){text(message,20,true);panel.addView(ProgressBar(a));return}
  val s=session
  if(s!=null){
   text(if(profile!=null)"My profile" else "Complete your profile",25,true)
   text(s.email,16)
   text(if(emailVerified)"Email verified" else "Email not verified",14,true).apply{setTextColor(if(emailVerified)a.green else Color.rgb(125,83,20));background=a.surface(if(emailVerified)a.mint else Color.rgb(255,245,222),10);setPadding(a.dp(10),a.dp(8),a.dp(10),a.dp(8))}
   if(message.isNotBlank())text(message)
   if(!emailVerified){
    text("Check that this is an email address you can access. If messages are missing, search Spam and All Mail for Rural Company.")
    button("Send verification email",false){runTask("Sending email…"){val fresh=renew(s.refresh);store(fresh);verify(fresh)}}
    button("I have verified my email",false){runTask("Checking verification…"){val fresh=renew(s.refresh);store(fresh);load(fresh);if(emailVerified)"Email verified." else "Firebase still reports an unverified email. Open the verification link first."}}
   }
   val name=field("Full name",profile?.optString("name").orEmpty())
   val mobile=field("Mobile number",profile?.optString("mobile").orEmpty(),InputType.TYPE_CLASS_PHONE)
   text("Mobile number is unverified. No SMS is sent on the free plan.")
   val town=field("Village, town or city",profile?.optString("town").orEmpty())
   button("Save profile"){
    val p=runCatching{AuthProfile.validate(name.text.toString(),mobile.text.toString(),town.text.toString())}.getOrElse{showError(it.message?:"Check your details");return@button}
    runTask("Saving profile…"){val fresh=renew(s.refresh);store(fresh);saveProfile(fresh,p);"Profile saved securely."}
   }
   button("Refresh account details",false){restore(force=true)}
   button("Sign out",false){clear();a.accountSessionChanged();mode="login";message="Signed out.";draw()}
  }else{
   val register=mode=="register"
   text(if(register)"Create your account" else "Welcome back",25,true)
   text(if(register)"Register using your email and basic contact details." else "Sign in securely with your email and password.")
   if(message.isNotBlank())text(message)
   val name=if(register)field("Full name") else null
   val email=field("Email address",emailDraft,InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS)
   val mobile=if(register)field("Mobile number",type=InputType.TYPE_CLASS_PHONE) else null
   val town=if(register)field("Village, town or city") else null
   val password=field("Password",type=InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD)
   val confirmation=if(register)field("Confirm password",type=InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD) else null
   if(register)text("We send an email verification link. Mobile number is not SMS-verified.")
   button(if(register)"Create account" else "Sign in"){
    val e=email.text.toString().trim();val pw=password.text.toString()
    if(!validEmail(e)){showError("Enter a valid email address.");return@button}
    if(pw.isEmpty()||(register&&pw.length<8)){showError(if(register)"Use at least 8 password characters." else "Enter your password.");return@button}
    if(register&&pw!=confirmation?.text.toString()){showError("Passwords do not match.");return@button}
    val p=if(register)runCatching{AuthProfile.validate(name!!.text.toString(),mobile!!.text.toString(),town!!.text.toString())}.getOrElse{showError(it.message?:"Check your details");return@button} else null
    emailDraft=e
    runTask(if(register)"Creating account…" else "Signing in…"){
     val fresh=fromCredentials(e,pw,register);store(fresh)
     if(p!=null){
      val saved=runCatching{saveProfile(fresh,p)}.isSuccess
      val sent=runCatching{verify(fresh)}
      "Account created. "+(if(saved)"Profile saved. " else "Complete and save your profile. ")+sent.getOrElse{"Verification request failed: "+errorText(it)}
     }else{load(fresh);""}
    }
   }
   if(!register)button("Forgot password?",false){
    val e=email.text.toString().trim();if(!validEmail(e)){showError("Enter your email address first.");return@button}
    emailDraft=e
    runTask("Requesting password reset…"){try{reset(e)}catch(ex:AuthFailure){if(ex.reason!="EMAIL_NOT_FOUND")throw ex};"If this account exists, a password reset email has been sent."}
   }
   button(if(register)"Already registered? Sign in" else "New customer? Register",false){emailDraft=email.text.toString().trim();mode=if(register)"login" else "register";message="";draw()}
   if(!register)button("Try mobile OTP demo",false){testOtp()}
  }
  button("Close",false){dialog?.dismiss()}
 }
 private fun testOtp(){
  val code=(100000+SecureRandom().nextInt(900000)).toString()
  val input=EditText(a).apply{hint="Enter test code";inputType=InputType.TYPE_CLASS_NUMBER}
  AlertDialog.Builder(a).setTitle("Mobile OTP · test only").setMessage("No SMS is sent and this does not sign you in or verify any mobile number.\n\nSample code: $code")
   .setView(input).setNegativeButton("Cancel",null).setPositiveButton("Check sample code"){_,_->a.notice(if(input.text.toString()==code)"Test code accepted. No account or mobile was verified." else "Test code incorrect.")}.show()
 }
}
